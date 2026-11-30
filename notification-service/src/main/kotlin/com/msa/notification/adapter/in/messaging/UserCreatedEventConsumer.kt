package com.msa.notification.adapter.`in`.messaging

import com.msa.notification.adapter.`in`.messaging.message.EventEnvelope
import com.msa.notification.adapter.`in`.messaging.message.UserCreatedPayloadV1
import com.msa.notification.application.port.inbound.SendWelcomeNotificationCommand
import com.msa.notification.application.port.inbound.SendWelcomeNotificationUseCase
import org.slf4j.LoggerFactory
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class UserCreatedEventConsumer(
    private val sendWelcomeNotificationUseCase: SendWelcomeNotificationUseCase
) {

    private val log = LoggerFactory.getLogger(javaClass)

    @RabbitListener(queues = ["\${app.rabbitmq.queue.user-created}"])
    fun consume(envelope: EventEnvelope<UserCreatedPayloadV1>) {
        val metadata = envelope.metadata
        val payload = envelope.payload

        log.info(
            "Received user created event. eventId={}, eventType={}, schemaVersion={}, source={}, userId={}",
            metadata.eventId,
            metadata.eventType,
            metadata.schemaVersion,
            metadata.source,
            payload.userId
        )

        when {
            metadata.schemaVersion.startsWith("1.") -> handleV1(metadata.eventId, payload)
            else -> log.warn(
                "Unsupported schema version ignored. eventId={}, schemaVersion={}",
                metadata.eventId,
                metadata.schemaVersion
            )
        }
    }

    private fun handleV1(eventId: UUID, payload: UserCreatedPayloadV1) {
        sendWelcomeNotificationUseCase.send(
            SendWelcomeNotificationCommand(
                eventId = eventId,
                userId = payload.userId,
                name = payload.name,
                email = payload.email
            )
        )
    }
}
