package com.msa.notification.adapter.out.email

import ch.qos.logback.classic.Level
import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import com.msa.notification.domain.model.WelcomeNotification
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import org.slf4j.LoggerFactory
import java.util.UUID

class LoggingEmailSenderAdapterTest : BehaviorSpec({

    Given("환영 알림 모델이 주어졌을 때") {
        val adapter = LoggingEmailSenderAdapter()
        val eventId = UUID.randomUUID()
        val userId = UUID.randomUUID()
        val notification = WelcomeNotification.forNewUser(
            eventId = eventId,
            userId = userId,
            name = "홍길동",
            email = "hong@example.com"
        )

        When("send를 호출하면") {
            val logger = LoggerFactory.getLogger(LoggingEmailSenderAdapter::class.java) as Logger
            val appender = ListAppender<ILoggingEvent>()
            appender.start()
            logger.addAppender(appender)

            try {
                adapter.send(notification)
            } finally {
                logger.detachAppender(appender)
            }

            Then("이메일 발송 완료 INFO 로그가 출력된다") {
                appender.list.size shouldBe 1
                appender.list[0].level shouldBe Level.INFO
                val message = appender.list[0].formattedMessage
                message shouldContain "이메일 발송 완료"
                message shouldContain userId.toString()
                message shouldContain "홍길동"
                message shouldContain "hong@example.com"
                message shouldContain eventId.toString()
            }
        }
    }
})
