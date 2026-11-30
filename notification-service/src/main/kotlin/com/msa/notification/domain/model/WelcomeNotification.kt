package com.msa.notification.domain.model

import java.util.UUID

data class WelcomeNotification(
    val eventId: UUID,
    val userId: UUID,
    val recipientName: String,
    val recipientEmail: String,
    val subject: String,
    val body: String
) {
    companion object {
        fun forNewUser(
            eventId: UUID,
            userId: UUID,
            name: String,
            email: String
        ): WelcomeNotification =
            WelcomeNotification(
                eventId = eventId,
                userId = userId,
                recipientName = name,
                recipientEmail = email,
                subject = "${name}님, 가입을 환영합니다!",
                body = "안녕하세요 ${name}님, 회원 가입이 정상적으로 완료되었습니다."
            )
    }
}
