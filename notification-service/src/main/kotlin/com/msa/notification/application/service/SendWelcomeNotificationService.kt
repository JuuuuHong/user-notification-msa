package com.msa.notification.application.service

import com.msa.notification.application.port.inbound.SendWelcomeNotificationCommand
import com.msa.notification.application.port.inbound.SendWelcomeNotificationUseCase
import com.msa.notification.application.port.outbound.SendEmailPort
import com.msa.notification.domain.model.WelcomeNotification
import org.springframework.stereotype.Service

@Service
class SendWelcomeNotificationService(
    private val sendEmailPort: SendEmailPort
) : SendWelcomeNotificationUseCase {

    override fun send(command: SendWelcomeNotificationCommand) {
        val notification = WelcomeNotification.forNewUser(
            eventId = command.eventId,
            userId = command.userId,
            name = command.name,
            email = command.email
        )
        sendEmailPort.send(notification)
    }
}
