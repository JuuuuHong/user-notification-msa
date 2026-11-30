package com.msa.user.adapter.out.messaging

import com.msa.user.adapter.out.messaging.config.RabbitMqProperties
import com.msa.user.adapter.out.messaging.message.EventEnvelope
import com.msa.user.adapter.out.messaging.message.EventMetadata
import com.msa.user.adapter.out.messaging.message.UserCreatedPayloadV1
import com.msa.user.application.port.outbound.PublishUserEventPort
import com.msa.user.domain.event.UserCreatedEvent
import org.slf4j.LoggerFactory
import org.springframework.amqp.core.MessageDeliveryMode
import org.springframework.amqp.rabbit.core.RabbitTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

@Component
class RabbitUserEventPublisher(
    private val rabbitTemplate: RabbitTemplate,
    private val rabbitMqProperties: RabbitMqProperties,
    @Value("\${spring.application.name:user-service}")
    private val serviceName: String
) : PublishUserEventPort {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun publishUserCreated(event: UserCreatedEvent) {
        val envelope = EventEnvelope(
            metadata = EventMetadata(
                eventId = event.eventId,
                eventType = UserCreatedPayloadV1.EVENT_TYPE,
                schemaVersion = UserCreatedPayloadV1.SCHEMA_VERSION,
                occurredAt = event.occurredAt,
                source = serviceName
            ),
            payload = UserCreatedPayloadV1.from(event)
        )

        val routingKey = rabbitMqProperties.routingKey.userCreated

        rabbitTemplate.convertAndSend(
            rabbitMqProperties.exchange,
            routingKey,
            envelope
        ) { message ->
            message.messageProperties.messageId = event.eventId.toString()
            message.messageProperties.type = routingKey
            message.messageProperties.deliveryMode = MessageDeliveryMode.PERSISTENT
            message.messageProperties.setHeader("eventType", UserCreatedPayloadV1.EVENT_TYPE)
            message.messageProperties.setHeader("schemaVersion", UserCreatedPayloadV1.SCHEMA_VERSION)
            message.messageProperties.setHeader("source", serviceName)
            message
        }

        log.info(
            "Published user created event. exchange={}, routingKey={}, eventId={}, userId={}",
            rabbitMqProperties.exchange,
            routingKey,
            event.eventId,
            event.userId
        )
    }
}
