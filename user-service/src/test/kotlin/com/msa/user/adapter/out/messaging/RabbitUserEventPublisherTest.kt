package com.msa.user.adapter.out.messaging

import com.msa.user.adapter.out.messaging.config.RabbitMqProperties
import com.msa.user.adapter.out.messaging.message.EventEnvelope
import com.msa.user.adapter.out.messaging.message.UserCreatedPayloadV1
import com.msa.user.domain.event.UserCreatedEvent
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
import org.springframework.amqp.core.MessageDeliveryMode
import org.springframework.amqp.core.MessagePostProcessor
import org.springframework.amqp.core.MessageProperties
import org.springframework.amqp.rabbit.core.RabbitTemplate
import java.time.Instant
import java.util.UUID

class RabbitUserEventPublisherTest : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerLeaf

    val rabbitTemplate = mockk<RabbitTemplate>()
    val properties = RabbitMqProperties(
        exchange = "user.events",
        routingKey = RabbitMqProperties.RoutingKey(userCreated = "user.created.v1")
    )
    val publisher = RabbitUserEventPublisher(
        rabbitTemplate = rabbitTemplate,
        rabbitMqProperties = properties,
        serviceName = "user-service"
    )

    Given("UserCreatedEvent가 주어졌을 때") {
        val eventId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val occurredAt = Instant.parse("2026-11-30T15:00:00Z")
        val event = UserCreatedEvent(
            eventId = eventId,
            userId = userId,
            name = "홍길동",
            email = "hong@example.com",
            occurredAt = occurredAt
        )

        val envelopeSlot = slot<EventEnvelope<UserCreatedPayloadV1>>()
        val postProcessorSlot = slot<MessagePostProcessor>()

        every {
            rabbitTemplate.convertAndSend(
                "user.events",
                "user.created.v1",
                capture(envelopeSlot),
                capture(postProcessorSlot)
            )
        } just runs

        When("publishUserCreated를 호출하면") {
            publisher.publishUserCreated(event)

            Then("metadata와 payload가 분리된 Envelope과 AMQP 속성이 user.created.v1으로 발행된다") {
                verify(exactly = 1) {
                    rabbitTemplate.convertAndSend(
                        "user.events",
                        "user.created.v1",
                        any<EventEnvelope<UserCreatedPayloadV1>>(),
                        any<MessagePostProcessor>()
                    )
                }

                val envelope = envelopeSlot.captured
                envelope.metadata.eventId shouldBe eventId
                envelope.metadata.eventType shouldBe "user.created"
                envelope.metadata.schemaVersion shouldBe "1.0"
                envelope.metadata.occurredAt shouldBe occurredAt
                envelope.metadata.source shouldBe "user-service"
                envelope.payload.userId shouldBe userId
                envelope.payload.name shouldBe "홍길동"
                envelope.payload.email shouldBe "hong@example.com"

                val processedMessage = postProcessorSlot.captured.postProcessMessage(
                    Message(ByteArray(0), MessageProperties())
                )
                processedMessage.messageProperties.messageId shouldBe eventId.toString()
                processedMessage.messageProperties.type shouldBe "user.created.v1"
                processedMessage.messageProperties.deliveryMode shouldBe MessageDeliveryMode.PERSISTENT
                processedMessage.messageProperties.headers["eventType"] shouldBe "user.created"
                processedMessage.messageProperties.headers["schemaVersion"] shouldBe "1.0"
                processedMessage.messageProperties.headers["source"] shouldBe "user-service"
            }
        }
    }
})
