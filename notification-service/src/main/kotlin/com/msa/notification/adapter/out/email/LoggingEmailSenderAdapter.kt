package com.msa.notification.adapter.out.email

import com.msa.notification.application.port.outbound.SendEmailPort
import com.msa.notification.domain.model.WelcomeNotification
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component

@Component
class LoggingEmailSenderAdapter : SendEmailPort {

    private val log = LoggerFactory.getLogger(javaClass)

    override fun send(notification: WelcomeNotification) {
        log.info(
            "이메일 발송 완료 - userId={}, name={}, email={}, subject={}, eventId={}",
            notification.userId,
            notification.recipientName,
            notification.recipientEmail,
            notification.subject,
            notification.eventId
        )
    }
}
