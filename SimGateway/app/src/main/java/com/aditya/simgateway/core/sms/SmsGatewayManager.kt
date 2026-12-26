package com.aditya.simgateway.core.sms

import android.app.Activity
import android.telephony.SmsManager
import com.aditya.simgateway.core.diagnostics.EventCategory
import com.aditya.simgateway.core.diagnostics.EventLogger
import com.aditya.simgateway.data.entity.MessageEntity
import com.aditya.simgateway.data.entity.MessageStatus
import com.aditya.simgateway.data.repository.DeviceRepository
import com.aditya.simgateway.data.repository.MessageRepository

class SmsGatewayManager(
    private val messageRepository: MessageRepository,
    private val deviceRepository: DeviceRepository,
    private val validator: SmsValidator,
    private val simRouter: SimRouter,
    private val dispatcher: SmsDispatcher,
    private val retryManager: SmsRetryManager
) {

    suspend fun sendSms(
        recipient: String,
        message: String,
        simSlot: Int,
        subscriptionId: Int
    ): SmsSendResult {
        return when (val validation = validator.validate(recipient, message)) {
            is SmsValidationResult.Invalid -> {
                EventLogger.logError(
                    source = "SmsGatewayManager",
                    message = "SMS validation failed",
                    payload = validation.reason
                )
                SmsSendResult.Failure(validation.reason)
            }

            is SmsValidationResult.Valid -> {
                if (runCatching { simRouter.resolveSubscriptionId(simSlot) }.getOrNull() != subscriptionId) {
                    val reason = "SIM changed. Select the active SIM again."
                    EventLogger.logError(
                        source = "SmsGatewayManager",
                        message = "SMS send aborted",
                        payload = reason
                    )
                    return SmsSendResult.Failure(reason)
                }

                val createdMessage = messageRepository.createMessage(
                    recipient = validation.recipient,
                    body = validation.message,
                    simSlot = simSlot,
                    status = MessageStatus.CREATED
                )
                EventLogger.logEvent(
                    category = EventCategory.SMS,
                    source = "SmsGatewayManager",
                    message = "SMS created",
                    payload = "messageId=${createdMessage.id}"
                )

                val queuedMessage = createdMessage.copy(status = MessageStatus.QUEUED)
                messageRepository.upsertMessage(queuedMessage)
                EventLogger.logEvent(
                    category = EventCategory.SMS,
                    source = "SmsGatewayManager",
                    message = "SMS queued",
                    payload = "messageId=${queuedMessage.id}, simSlot=${queuedMessage.simSlot + 1}"
                )

                return dispatchMessage(queuedMessage, subscriptionId)
            }
        }
    }

    private suspend fun retryMessage(messageId: String, subscriptionId: Int) {
        val existingMessage = messageRepository.getMessageById(messageId) ?: return
        if (existingMessage.status != MessageStatus.FAILED) return
        val retryingMessage = existingMessage.copy(
            status = MessageStatus.RETRYING,
            retryCount = existingMessage.retryCount + 1,
            failureReason = null
        )
        messageRepository.upsertMessage(retryingMessage)
        EventLogger.logEvent(
            category = EventCategory.SMS,
            source = "SmsGatewayManager",
            message = "Retrying SMS",
            payload = "messageId=${retryingMessage.id}, retryCount=${retryingMessage.retryCount}"
        )
        dispatchMessage(retryingMessage, subscriptionId)
    }

    suspend fun handleSentResult(
        messageId: String,
        resultCode: Int,
        subscriptionId: Int,
        attempt: Int
    ) {
        val existingMessage = messageRepository.getMessageById(messageId) ?: return
        if (!existingMessage.acceptsSentCallback(attempt)) return
        when (resultCode) {
            Activity.RESULT_OK -> {
                val sentMessage = existingMessage.copy(
                    status = MessageStatus.SENT,
                    sentAt = existingMessage.sentAt ?: System.currentTimeMillis(),
                    failureReason = null
                )
                messageRepository.upsertMessage(sentMessage)
                EventLogger.logEvent(
                    category = EventCategory.SMS,
                    source = "SmsSentReceiver",
                    message = "SMS sent",
                    payload = "messageId=${sentMessage.id}"
                )
            }

            SmsManager.RESULT_ERROR_NO_SERVICE,
            SmsManager.RESULT_ERROR_RADIO_OFF -> {
                val subscription = subscriptionId.takeIf { it >= 0 }
                handleSendFailure(existingMessage, "Mobile service unavailable", subscription)
            }
            else -> handleSendFailure(existingMessage, "SMS submission failed (code=$resultCode)")
        }
    }

    suspend fun handleDeliveredResult(
        messageId: String,
        resultCode: Int
    ) {
        val existingMessage = messageRepository.getMessageById(messageId) ?: return
        if (resultCode == Activity.RESULT_OK) {
            val deliveredMessage = existingMessage.copy(
                status = MessageStatus.DELIVERED,
                sentAt = existingMessage.sentAt ?: System.currentTimeMillis(),
                deliveredAt = System.currentTimeMillis(),
                failureReason = null
            )
            messageRepository.upsertMessage(deliveredMessage)
            EventLogger.logEvent(
                category = EventCategory.SMS,
                source = "SmsDeliveredReceiver",
                message = "SMS delivered",
                payload = "messageId=${deliveredMessage.id}"
            )
        } else {
            EventLogger.logWarning(
                source = "SmsDeliveredReceiver",
                message = "Delivery report received without confirmation",
                payload = "messageId=$messageId, resultCode=$resultCode"
            )
        }
    }

    suspend fun getDefaultSimSlot(): Int? = deviceRepository.loadConfig()?.defaultSimSlot

    private suspend fun dispatchMessage(message: MessageEntity, subscriptionId: Int): SmsSendResult {
        return runCatching {
            val sending = message.copy(
                status = MessageStatus.SENDING,
                failureReason = null
            )
            messageRepository.upsertMessage(sending)

            val config = deviceRepository.loadConfig()
            val smsManager = simRouter.getSmsManager(sending.simSlot, subscriptionId)
            dispatcher.dispatch(
                messageId = sending.id,
                recipient = sending.recipient,
                body = sending.body,
                simSlot = sending.simSlot,
                subscriptionId = subscriptionId,
                attempt = sending.retryCount,
                smsManager = smsManager,
                requestDeliveryReport = config?.deliveryReportsEnabled ?: true
            )
            EventLogger.logEvent(
                category = EventCategory.SMS,
                source = "SmsGatewayManager",
                message = "SMS dispatched to framework",
                payload = "messageId=${sending.id}"
            )
            SmsSendResult.Success(sending.id)
        }.getOrElse { throwable ->
            if (throwable is kotlinx.coroutines.CancellationException) throw throwable
            handleSendFailure(message, "Could not submit SMS. Check SIM and permissions.")
            SmsSendResult.Failure("Could not submit SMS. Check SIM and permissions.")
        }
    }

    private suspend fun handleSendFailure(
        message: MessageEntity,
        reason: String,
        retrySubscription: Int? = null
    ) {
        val failedMessage = message.copy(
            status = MessageStatus.FAILED,
            failureReason = reason
        )
        messageRepository.upsertMessage(failedMessage)
        EventLogger.logEvent(
            category = EventCategory.SMS,
            source = "SmsGatewayManager",
            message = "SMS failed",
            payload = "messageId=${message.id}, reason=$reason"
        )

        if (retrySubscription == null) return
        val maxRetryCount = deviceRepository.loadConfig()?.maxRetryCount ?: DeviceRepository.DEFAULT_MAX_RETRY_COUNT
        retryManager.scheduleRetry(
            messageId = message.id,
            retryCount = message.retryCount,
            maxRetryCount = maxRetryCount,
            onRetry = { id -> retryMessage(id, retrySubscription) }
        )
    }

}

internal fun MessageEntity.acceptsSentCallback(attempt: Int): Boolean =
    status == MessageStatus.SENDING && retryCount == attempt

sealed interface SmsSendResult {
    data class Success(val messageId: String) : SmsSendResult
    data class Failure(val reason: String) : SmsSendResult
}
