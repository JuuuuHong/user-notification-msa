package com.msa.notification.adapter.`in`.messaging.message

import com.fasterxml.jackson.annotation.JsonIgnoreProperties
import java.util.UUID

@JsonIgnoreProperties(ignoreUnknown = true)
data class UserCreatedPayloadV1(
    val userId: UUID,
    val name: String,
    val email: String
)
