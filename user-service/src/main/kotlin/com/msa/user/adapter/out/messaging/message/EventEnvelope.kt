package com.msa.user.adapter.out.messaging.message

import java.time.Instant
import java.util.UUID

data class EventEnvelope<T>(
    val metadata: EventMetadata,
    val payload: T
)

data class EventMetadata(
    val eventId: UUID,
    val eventType: String,
    val schemaVersion: String,
    val occurredAt: Instant,
    val source: String
)
