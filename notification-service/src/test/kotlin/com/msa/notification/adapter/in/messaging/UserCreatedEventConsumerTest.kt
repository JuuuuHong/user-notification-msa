package com.msa.notification.adapter.`in`.messaging

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.SerializationFeature
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.msa.notification.adapter.`in`.messaging.config.RabbitMqConfig
import com.msa.notification.adapter.`in`.messaging.config.RabbitMqProperties
import com.msa.notification.adapter.`in`.messaging.message.EventEnvelope
import com.msa.notification.adapter.`in`.messaging.message.EventMetadata
import com.msa.notification.application.port.inbound.SendWelcomeNotificationCommand
import com.msa.notification.application.port.inbound.SendWelcomeNotificationUseCase
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import org.springframework.amqp.AmqpRejectAndDontRequeueException
import org.springframework.amqp.core.Message
import org.springframework.amqp.core.MessageProperties
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter
import java.time.Instant
import java.util.UUID

class UserCreatedEventConsumerTest : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerLeaf

    val objectMapper = jacksonObjectMapper()
        .registerModule(JavaTimeModule())
        .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)

    val rabbitMqProperties = RabbitMqProperties(
        exchange = "user.events",
        dlx = "user.events.dlx",
        queue = RabbitMqProperties.Queue(
            userCreated = "notification.user-created.v1.queue",
            userCreatedDlq = "notification.user-created.v1.dlq"
        ),
        routingKey = RabbitMqProperties.RoutingKey(
            userCreated = "user.created.v1",
            userCreatedDlq = "user.created.v1.dlq"
        )
    )
    val rabbitMqConfig = RabbitMqConfig(rabbitMqProperties)
    val converter = rabbitMqConfig.messageConverter(objectMapper) as Jackson2JsonMessageConverter
    val consumeMethod = UserCreatedEventConsumer::class.java.getMethod(
        "consume",
        EventEnvelope::class.java,
        String::class.java
    )

    val sendWelcomeNotificationUseCase = mockk<SendWelcomeNotificationUseCase>()
    val consumer = UserCreatedEventConsumer(
        sendWelcomeNotificationUseCase = sendWelcomeNotificationUseCase,
        objectMapper = objectMapper
    )

    Given("schemaVersion 1.0의 신규 가입 이벤트가 수신되었을 때") {
        val eventId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val payloadNode: JsonNode = objectMapper.readTree(
            """{"userId":"$userId","name":"홍길동","email":"hong@example.com"}"""
        )
        val envelope = EventEnvelope(
            metadata = EventMetadata(
                eventId = eventId,
                eventType = "user.created",
                schemaVersion = "1.0",
                occurredAt = Instant.parse("2026-11-30T15:00:00Z"),
                source = "user-service"
            ),
            payload = payloadNode
        )
        val commandSlot = slot<SendWelcomeNotificationCommand>()
        every { sendWelcomeNotificationUseCase.send(capture(commandSlot)) } just runs

        When("consume을 호출하면") {
            consumer.consume(envelope, "1.0")

            Then("SendWelcomeNotificationUseCase가 정상 호출된다") {
                verify(exactly = 1) { sendWelcomeNotificationUseCase.send(any()) }
                commandSlot.captured.eventId shouldBe eventId
                commandSlot.captured.userId shouldBe userId
                commandSlot.captured.name shouldBe "홍길동"
                commandSlot.captured.email shouldBe "hong@example.com"
            }
        }
    }

    Given("v1 필수 필드(name)가 없는 호환 불가 v2.0 JSON 메시지가 도착했을 때") {
        val eventId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val incompatibleV2Json = """
            {
                "metadata": {
                    "eventId": "$eventId",
                    "eventType": "user.created",
                    "schemaVersion": "2.0",
                    "occurredAt": "2026-11-30T15:00:00Z",
                    "source": "user-service"
                },
                "payload": {
                    "userId": "$userId",
                    "fullName": "김철수",
                    "email": "kim@example.com"
                }
            }
        """.trimIndent()

        val messageProperties = MessageProperties().apply {
            contentType = MessageProperties.CONTENT_TYPE_JSON
            setHeader("schemaVersion", "2.0")
            inferredArgumentType = consumeMethod.genericParameterTypes[0]
        }
        val amqpMessage = Message(incompatibleV2Json.toByteArray(), messageProperties)

        When("JsonNode Envelope로 역직렬화 후 consume을 호출하면") {
            @Suppress("UNCHECKED_CAST")
            val converted = converter.fromMessage(amqpMessage) as EventEnvelope<JsonNode>

            Then("역직렬화 오류 없이 버전 분기에서 DLQ 라우팅 예외를 발생시키고 유스케이스는 호출되지 않는다") {
                shouldThrow<AmqpRejectAndDontRequeueException> {
                    consumer.consume(converted, "2.0")
                }
                verify(exactly = 0) { sendWelcomeNotificationUseCase.send(any()) }
            }
        }
    }

    Given("다른 서비스 __TypeId__ 헤더와 미래 확장 필드가 포함된 v1.1 JSON 메시지가 도착했을 때") {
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

        val messageProperties = MessageProperties().apply {
            contentType = MessageProperties.CONTENT_TYPE_JSON
            setHeader("__TypeId__", "com.msa.user.adapter.out.messaging.message.EventEnvelope")
            inferredArgumentType = consumeMethod.genericParameterTypes[0]
        }
        val amqpMessage = Message(rawJson.toByteArray(), messageProperties)

        val commandSlot = slot<SendWelcomeNotificationCommand>()
        every { sendWelcomeNotificationUseCase.send(capture(commandSlot)) } just runs

        When("INFERRED 타입 컨버터로 역직렬화하여 consume을 실행하면") {
            @Suppress("UNCHECKED_CAST")
            val converted = converter.fromMessage(amqpMessage) as EventEnvelope<JsonNode>
            consumer.consume(converted, null)

            Then("producer 패키지명과 신규 필드에 영향받지 않고 정상 처리된다") {
                verify(exactly = 1) { sendWelcomeNotificationUseCase.send(any()) }
                commandSlot.captured.userId shouldBe userId
                commandSlot.captured.name shouldBe "김철수"
                commandSlot.captured.email shouldBe "kim@example.com"
            }
        }
    }

    Given("RabbitMQ 큐 설정을 검증할 때") {
        When("userCreatedQueue 빈을 생성하면") {
            val queue = rabbitMqConfig.userCreatedQueue()

            Then("durable 설정과 DLX/DLQ 라우팅 인자가 포함된다") {
                queue.isDurable shouldBe true
                queue.arguments["x-dead-letter-exchange"] shouldBe "user.events.dlx"
                queue.arguments["x-dead-letter-routing-key"] shouldBe "user.created.v1.dlq"
            }
        }
    }
})
