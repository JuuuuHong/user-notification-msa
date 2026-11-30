package com.msa.notification.adapter.`in`.messaging.message

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.time.Instant
import java.util.UUID

@JsonIgnoreProperties(ignoreUnknown = true)
data class EventEnvelope<T>(
    val metadata: EventMetadata,
    val payload: T
)

@JsonIgnoreProperties(ignoreUnknown = true)
data class EventMetadata(
    val eventId: UUID,
    val eventType: String,
    val schemaVersion: String,
    val occurredAt: Instant,
    val source: String
)
