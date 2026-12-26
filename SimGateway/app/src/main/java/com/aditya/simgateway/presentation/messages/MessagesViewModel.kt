package com.aditya.simgateway.presentation.messages

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.aditya.simgateway.SimGatewayApplication
import com.aditya.simgateway.core.device.SimInfoProvider
import com.aditya.simgateway.core.sms.SmsGatewayManager
import com.aditya.simgateway.core.sms.SmsSendResult
import com.aditya.simgateway.data.entity.MessageEntity
import com.aditya.simgateway.data.entity.MessageStatus
import com.aditya.simgateway.data.repository.MessageRepository
import com.aditya.simgateway.domain.model.SimInfo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MessageFilter(val label: String) {
    ALL("All"),
    QUEUED("Queued"),
    SENT("Sent"),
    DELIVERED("Delivered"),
    FAILED("Failed")
}

data class MessagesUiState(
    val filter: MessageFilter = MessageFilter.ALL,
    val recipient: String = "",
    val body: String = "",
    val selectedSimSlot: Int = -1,
    val submittedId: String? = null,
    val sendResultMessage: String? = null,
    val isSending: Boolean = false,
    val defaultSimSlot: Int? = null,
    val simOptions: List<SimInfo> = emptyList()
)

class MessagesViewModel(application: Application) : AndroidViewModel(application) {

    private val appContainer = (application as SimGatewayApplication).appContainer
    private val messageRepository: MessageRepository = appContainer.messageRepository
    private val smsGatewayManager: SmsGatewayManager = appContainer.smsGatewayManager
    private val simInfoProvider = SimInfoProvider()
    private val formState = MutableStateFlow(MessagesUiState())

    val uiState: StateFlow<MessagesUiState> = formState

    val messages: StateFlow<List<MessageEntity>> = combine(
        messageRepository.fetchMessageHistory(),
        formState
    ) { messages, state ->
        messages.filter { message ->
            when (state.filter) {
                MessageFilter.ALL -> true
                MessageFilter.QUEUED -> message.status in setOf(
                    MessageStatus.CREATED,
                    MessageStatus.QUEUED,
                    MessageStatus.SENDING,
                    MessageStatus.RETRYING
                )
                MessageFilter.SENT -> message.status == MessageStatus.SENT
                MessageFilter.DELIVERED -> message.status == MessageStatus.DELIVERED
                MessageFilter.FAILED -> message.status == MessageStatus.FAILED
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList()
    )

    init {
        refreshSimOptions()
        viewModelScope.launch {
            val defaultSimSlot = smsGatewayManager.getDefaultSimSlot()
            formState.update {
                it.copy(
                    selectedSimSlot = it.simOptions.find { sim ->
                        sim.slotIndex == defaultSimSlot && it.selectedSimSlot < 0
                    }?.slotIndex ?: it.selectedSimSlot,
                    defaultSimSlot = defaultSimSlot
                )
            }
        }
    }

    fun messageDetails(messageId: String): Flow<MessageEntity?> {
        return messageRepository.observeMessageById(messageId)
    }

    fun setFilter(filter: MessageFilter) {
        formState.update { it.copy(filter = filter) }
    }

    fun updateRecipient(value: String) {
        formState.update { it.copy(recipient = value, sendResultMessage = null) }
    }

    fun updateBody(value: String) {
        formState.update { it.copy(body = value, sendResultMessage = null) }
    }

    fun selectSim(slot: Int) {
        formState.update { it.copy(selectedSimSlot = slot, sendResultMessage = null) }
    }

    fun refreshSimOptions() {
        val sims = simInfoProvider.getSimInfo(getApplication()).filter { it.slotIndex >= 0 }
        formState.update { state ->
            val previous = state.simOptions.find { it.slotIndex == state.selectedSimSlot }
            val selected = if (previous != null) {
                sims.find { it.subscriptionId == previous.subscriptionId }
            } else {
                sims.find { it.slotIndex == state.defaultSimSlot } ?: sims.singleOrNull()
            }
            state.copy(simOptions = sims, selectedSimSlot = selected?.slotIndex ?: -1)
        }
    }

    fun sendTestSms() {
        val snapshot = formState.value
        if (snapshot.isSending || snapshot.submittedId != null) return
        val selected = snapshot.simOptions.find { it.slotIndex == snapshot.selectedSimSlot } ?: return
        formState.update { it.copy(isSending = true, sendResultMessage = null) }
        viewModelScope.launch {
            try {
                val result = smsGatewayManager.sendSms(
                    recipient = snapshot.recipient,
                    message = snapshot.body,
                    simSlot = selected.slotIndex,
                    subscriptionId = selected.subscriptionId
                )
                formState.update {
                    when (result) {
                        is SmsSendResult.Success -> it.copy(submittedId = result.messageId, body = "")
                        is SmsSendResult.Failure -> it.copy(sendResultMessage = result.reason)
                    }
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                formState.update { it.copy(sendResultMessage = "Check message history before trying again.") }
            } finally {
                formState.update { it.copy(isSending = false) }
            }
        }
    }
}
