package com.msa.user.adapter.out.persistence.repository

import com.msa.user.adapter.out.persistence.entity.UserJpaEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface UserJpaRepository : JpaRepository<UserJpaEntity, UUID> {
    fun existsByEmail(email: String): Boolean
    fun findByEmail(email: String): UserJpaEntity?
    fun findAllByNameContainingIgnoreCase(keyword: String): List<UserJpaEntity>
}
