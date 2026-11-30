package com.msa.user.adapter.out.event

import com.msa.user.application.port.outbound.PublishDomainEventPort
import com.msa.user.domain.event.UserCreatedEvent
import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component

@Component
class SpringDomainEventPublisher(
    private val applicationEventPublisher: ApplicationEventPublisher
) : PublishDomainEventPort {

    override fun publish(event: UserCreatedEvent) {
        applicationEventPublisher.publishEvent(event)
    }
}
