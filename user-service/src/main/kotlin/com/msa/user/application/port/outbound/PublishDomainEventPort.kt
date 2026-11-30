package com.msa.user.application.port.outbound

import com.msa.user.domain.event.UserCreatedEvent

interface PublishDomainEventPort {
    fun publish(event: UserCreatedEvent)
}
