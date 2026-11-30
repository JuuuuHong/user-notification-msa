package com.msa.user.application.port.outbound

import com.msa.user.domain.event.UserCreatedEvent

interface PublishUserEventPort {
    fun publishUserCreated(event: UserCreatedEvent)
}
