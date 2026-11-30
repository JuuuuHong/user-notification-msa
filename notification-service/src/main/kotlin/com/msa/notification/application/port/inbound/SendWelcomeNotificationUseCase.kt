package com.msa.notification.application.port.inbound

import java.util.UUID

interface SendWelcomeNotificationUseCase {
    fun send(command: SendWelcomeNotificationCommand)
}

data class SendWelcomeNotificationCommand(
    val eventId: UUID,
    val userId: UUID,
    val name: String,
    val email: String
)
