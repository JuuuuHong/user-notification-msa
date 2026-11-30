package com.msa.user.adapter.out.messaging.message

import com.msa.user.domain.event.UserCreatedEvent
import java.util.UUID

data class UserCreatedPayloadV1(
    val userId: UUID,
    val name: String,
    val email: String
) {
    companion object {
        const val EVENT_TYPE = "user.created"
        const val SCHEMA_VERSION = "1.0"

        fun from(event: UserCreatedEvent): UserCreatedPayloadV1 =
            UserCreatedPayloadV1(
                userId = event.userId,
                name = event.name,
                email = event.email
            )
    }
}
