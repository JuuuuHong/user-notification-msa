package com.msa.user.adapter.out.messaging

import com.fasterxml.jackson.databind.ObjectMapper
import com.msa.user.adapter.out.messaging.config.RabbitMqConfig
import com.msa.user.adapter.out.messaging.config.RabbitMqProperties
import com.msa.user.adapter.out.messaging.message.EventEnvelope
import com.msa.user.adapter.out.messaging.message.EventMetadata
import com.msa.user.adapter.out.messaging.message.UserCreatedPayloadV1
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.amqp.core.MessageProperties
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.json.JsonTest
import java.time.Instant
import java.util.*

@JsonTest
class UserCreatedEventJsonTest {

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @Test
    @DisplayName("UserCreatedEvent를 EventEnvelope JSON으로 직렬화하고 __TypeId__ 헤더를 제외한다")
    fun serializesWireFormatWithoutTypeIdHeader() {
        val eventId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val occurredAt = Instant.parse("2026-12-01T12:00:00Z")

        val envelope = EventEnvelope(
            metadata = EventMetadata(
                eventId = eventId,
                eventType = UserCreatedPayloadV1.EVENT_TYPE,
                schemaVersion = UserCreatedPayloadV1.SCHEMA_VERSION,
                occurredAt = occurredAt,
                source = "user-service"
            ),
            payload = UserCreatedPayloadV1(
                userId = userId,
                name = "홍길동",
                email = "hong@example.com"
            )
        )

        val config = RabbitMqConfig(
            RabbitMqProperties(
                exchange = "user.events",
                routingKey = RabbitMqProperties.RoutingKey(userCreated = "user.created.v1")
            )
        )
        val converter = config.messageConverter(objectMapper)
        val message = converter.toMessage(envelope, MessageProperties())

        message.messageProperties.headers["__TypeId__"] shouldBe null

        val root = objectMapper.readTree(message.body)
        root["metadata"]["eventId"].asText() shouldBe eventId.toString()
        root["metadata"]["eventType"].asText() shouldBe "user.created"
        root["metadata"]["schemaVersion"].asText() shouldBe "1.0"
        root["metadata"]["occurredAt"].asText() shouldBe "2026-12-01T12:00:00Z"
        root["metadata"]["source"].asText() shouldBe "user-service"
        root["payload"]["userId"].asText() shouldBe userId.toString()
        root["payload"]["name"].asText() shouldBe "홍길동"
        root["payload"]["email"].asText() shouldBe "hong@example.com"
    }
}
