package com.msa.notification.application.service

import com.msa.notification.application.port.inbound.SendWelcomeNotificationCommand
import com.msa.notification.application.port.outbound.SendEmailPort
import com.msa.notification.domain.model.WelcomeNotification
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import java.util.UUID

class SendWelcomeNotificationServiceTest : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerLeaf

    val sendEmailPort = mockk<SendEmailPort>()
    val service = SendWelcomeNotificationService(sendEmailPort = sendEmailPort)

    Given("신규 가입 알림 요청 커맨드가 주어졌을 때") {
        val eventId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val command = SendWelcomeNotificationCommand(
            eventId = eventId,
            userId = userId,
            name = "홍길동",
            email = "hong@example.com"
        )
        val notificationSlot = slot<WelcomeNotification>()

        every { sendEmailPort.send(capture(notificationSlot)) } just runs

        When("send를 호출하면") {
            service.send(command)

            Then("환영 이메일 도메인 모델이 생성되어 SendEmailPort로 전달된다") {
                verify(exactly = 1) { sendEmailPort.send(any()) }

                val notification = notificationSlot.captured
                notification.eventId shouldBe eventId
                notification.userId shouldBe userId
                notification.recipientName shouldBe "홍길동"
                notification.recipientEmail shouldBe "hong@example.com"
                notification.subject shouldBe "홍길동님, 가입을 환영합니다!"
            }
        }
    }
})
