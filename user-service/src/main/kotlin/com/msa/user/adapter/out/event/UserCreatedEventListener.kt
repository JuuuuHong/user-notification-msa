package com.msa.user.adapter.out.event

import com.msa.user.application.port.outbound.PublishUserEventPort
import com.msa.user.domain.event.UserCreatedEvent
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

@Component
class UserCreatedEventListener(
    private val publishUserEventPort: PublishUserEventPort
) {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun handle(event: UserCreatedEvent) {
        publishUserEventPort.publishUserCreated(event)
    }
}
