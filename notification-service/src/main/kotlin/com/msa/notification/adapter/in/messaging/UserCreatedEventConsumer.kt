package com.msa.notification.adapter.`in`.messaging

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.msa.notification.adapter.`in`.messaging.message.EventEnvelope
import com.msa.notification.adapter.`in`.messaging.message.UserCreatedPayloadV1
import com.msa.notification.application.port.inbound.SendWelcomeNotificationCommand
import com.msa.notification.application.port.inbound.SendWelcomeNotificationUseCase
import org.slf4j.LoggerFactory
import org.springframework.amqp.AmqpRejectAndDontRequeueException
import org.springframework.amqp.rabbit.annotation.RabbitListener
import org.springframework.messaging.handler.annotation.Header
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class UserCreatedEventConsumer(
    private val sendWelcomeNotificationUseCase: SendWelcomeNotificationUseCase,
    private val objectMapper: ObjectMapper
) {

    private val log = LoggerFactory.getLogger(javaClass)

    @RabbitListener(queues = ["\${app.rabbitmq.queue.user-created}"])
    fun consume(
        envelope: EventEnvelope<JsonNode>,
        @Header(name = "schemaVersion", required = false) headerVersion: String? = null
    ) {
        val metadata = envelope.metadata
        val schemaVersion = headerVersion ?: metadata.schemaVersion

        log.info(
            "Received user created event. eventId={}, eventType={}, schemaVersion={}, source={}",
            metadata.eventId,
            metadata.eventType,
            schemaVersion,
            metadata.source
        )

        if (!schemaVersion.startsWith("1.")) {
            log.warn(
                "Unsupported schema version routed to DLQ. eventId={}, schemaVersion={}",
                metadata.eventId,
                schemaVersion
            )
            throw AmqpRejectAndDontRequeueException("Unsupported schema version: $schemaVersion")
        }

        val payload = objectMapper.treeToValue(envelope.payload, UserCreatedPayloadV1::class.java)
        handleV1(metadata.eventId, payload)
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
