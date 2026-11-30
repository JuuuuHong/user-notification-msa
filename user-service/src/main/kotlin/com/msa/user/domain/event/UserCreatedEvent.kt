package com.msa.user.domain.event

import com.msa.user.domain.model.User
import java.time.Instant
import java.util.UUID

data class UserCreatedEvent(
    val eventId: UUID = UUID.randomUUID(),
    val userId: UUID,
    val name: String,
    val email: String,
    val occurredAt: Instant = Instant.now()
) {
    companion object {
        fun from(user: User): UserCreatedEvent =
            UserCreatedEvent(
                userId = user.id,
                name = user.name,
                email = user.email,
                occurredAt = user.createdAt
            )
    }
}
