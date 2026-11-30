package com.msa.user.adapter.out.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Table
import java.time.Instant
import java.util.UUID

@Entity
@Table(name = "users")
class UserJpaEntity(
    id: UUID,

    @Column(name = "name", nullable = false, length = 100)
    val name: String,

    @Column(name = "email", nullable = false, unique = true, length = 255)
    val email: String,

    createdAt: Instant = Instant.now()
) : BaseUUIDEntity(id = id, createdAt = createdAt)
