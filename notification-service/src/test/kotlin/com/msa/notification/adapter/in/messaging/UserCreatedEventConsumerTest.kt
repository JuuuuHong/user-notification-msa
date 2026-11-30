package com.msa.notification.adapter.`in`.messaging

import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.msa.notification.adapter.`in`.messaging.config.RabbitMqConfig
import com.msa.notification.adapter.`in`.messaging.config.RabbitMqProperties
import com.msa.notification.adapter.`in`.messaging.message.EventEnvelope
import com.msa.notification.adapter.`in`.messaging.message.EventMetadata
import com.msa.notification.adapter.`in`.messaging.message.UserCreatedPayloadV1
import com.msa.notification.application.port.inbound.SendWelcomeNotificationCommand
import com.msa.notification.application.port.inbound.SendWelcomeNotificationUseCase
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import org.springframework.amqp.core.Message
import org.springframework.amqp.core.MessageProperties
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter
import java.time.Instant
import java.util.UUID

class UserCreatedEventConsumerTest : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerLeaf

    val sendWelcomeNotificationUseCase = mockk<SendWelcomeNotificationUseCase>()
    val consumer = UserCreatedEventConsumer(
        sendWelcomeNotificationUseCase = sendWelcomeNotificationUseCase
    )

    Given("schemaVersion 1.0의 신규 가입 이벤트가 수신되었을 때") {
        val eventId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val envelope = EventEnvelope(
            metadata = EventMetadata(
                eventId = eventId,
                eventType = "user.created",
                schemaVersion = "1.0",
                occurredAt = Instant.parse("2026-11-30T15:00:00Z"),
                source = "user-service"
            ),
            payload = UserCreatedPayloadV1(
                userId = userId,
                name = "홍길동",
                email = "hong@example.com"
            )
        )
        val commandSlot = slot<SendWelcomeNotificationCommand>()
        every { sendWelcomeNotificationUseCase.send(capture(commandSlot)) } just runs

        When("consume을 호출하면") {
            consumer.consume(envelope)

            Then("SendWelcomeNotificationUseCase가 정상 호출된다") {
                verify(exactly = 1) { sendWelcomeNotificationUseCase.send(any()) }
                commandSlot.captured.eventId shouldBe eventId
                commandSlot.captured.userId shouldBe userId
                commandSlot.captured.name shouldBe "홍길동"
                commandSlot.captured.email shouldBe "hong@example.com"
            }
        }
    }

    Given("지원하지 않는 메이저 버전(2.0) 이벤트가 수신되었을 때") {
        val envelope = EventEnvelope(
            metadata = EventMetadata(
                eventId = UUID.randomUUID(),
                eventType = "user.created",
                schemaVersion = "2.0",
                occurredAt = Instant.parse("2026-11-30T15:00:00Z"),
                source = "user-service"
            ),
            payload = UserCreatedPayloadV1(
                userId = UUID.randomUUID(),
                name = "홍길동",
                email = "hong@example.com"
            )
        )

        When("consume을 호출하면") {
            consumer.consume(envelope)

            Then("유스케이스가 호출되지 않고 무시된다") {
                verify(exactly = 0) { sendWelcomeNotificationUseCase.send(any()) }
            }
        }
    }

    Given("다른 서비스 __TypeId__ 헤더와 미래 확장 필드가 포함된 JSON 메시지가 도착했을 때") {
        val eventId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val rawJson = """
            {
                "metadata": {
                    "eventId": "$eventId",
                    "eventType": "user.created",
                    "schemaVersion": "1.1",
                    "occurredAt": "2026-11-30T15:00:00Z",
                    "source": "user-service",
                    "traceId": "future-trace-id"
                },
                "payload": {
                    "userId": "$userId",
                    "name": "김철수",
                    "email": "kim@example.com",
                    "marketingOptIn": true
                }
            }
        """.trimIndent()

        val objectMapper = jacksonObjectMapper()
            .registerModule(JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)

        val rabbitMqConfig = RabbitMqConfig(
            RabbitMqProperties(
                exchange = "user.events",
                queue = RabbitMqProperties.Queue(userCreated = "notification.user-created.v1.queue"),
                routingKey = RabbitMqProperties.RoutingKey(userCreated = "user.created.v1")
            )
        )
        val converter = rabbitMqConfig.messageConverter(objectMapper) as Jackson2JsonMessageConverter

        val consumeMethod = UserCreatedEventConsumer::class.java.getMethod("consume", EventEnvelope::class.java)
        val messageProperties = MessageProperties().apply {
            contentType = MessageProperties.CONTENT_TYPE_JSON
            setHeader("__TypeId__", "com.msa.user.adapter.out.messaging.message.EventEnvelope")
            inferredArgumentType = consumeMethod.genericParameterTypes[0]
        }
        val amqpMessage = Message(rawJson.toByteArray(), messageProperties)

        every { sendWelcomeNotificationUseCase.send(any()) } just runs

        When("INFERRED 타입 컨버터로 역직렬화하여 consume을 실행하면") {
            @Suppress("UNCHECKED_CAST")
            val converted = converter.fromMessage(amqpMessage) as EventEnvelope<UserCreatedPayloadV1>
            consumer.consume(converted)

            Then("producer 패키지명과 신규 필드에 영향받지 않고 정상 처리된다") {
                converted.metadata.schemaVersion shouldBe "1.1"
                converted.payload.userId shouldBe userId
                converted.payload.name shouldBe "김철수"
                converted.payload.email shouldBe "kim@example.com"
                verify(exactly = 1) { sendWelcomeNotificationUseCase.send(any()) }
            }
        }
    }
})
