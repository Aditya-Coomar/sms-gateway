package com.aditya.simgateway

import com.aditya.simgateway.core.sms.acceptsSentCallback
import com.aditya.simgateway.data.entity.MessageEntity
import com.aditya.simgateway.data.entity.MessageStatus
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmsCallbackTest {
    private val sending = MessageEntity(
        id = "example", recipient = "1234567890", body = "Test", simSlot = 0,
        status = MessageStatus.SENDING, retryCount = 1, createdAt = 0L,
        sentAt = null, deliveredAt = null, failureReason = null
    )

    @Test
    fun onlyTheCurrentAttemptCanCompleteSubmission() {
        assertTrue(sending.acceptsSentCallback(1))
        assertFalse(sending.acceptsSentCallback(0))
    }

    @Test
    fun lateCallbacksCannotOverwriteDeliveryOrScheduleAnotherRetry() {
        for (status in listOf(MessageStatus.DELIVERED, MessageStatus.SENT, MessageStatus.FAILED)) {
            assertFalse(sending.copy(status = status).acceptsSentCallback(1))
        }
    }
}