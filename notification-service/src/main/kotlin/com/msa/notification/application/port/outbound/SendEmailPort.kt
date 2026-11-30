package com.msa.notification.application.port.outbound

import com.msa.notification.domain.model.WelcomeNotification

interface SendEmailPort {
    fun send(notification: WelcomeNotification)
}
