package com.msa.user.application.port.outbound

import com.msa.user.domain.model.User
import java.util.UUID

interface LoadUserPort {
    fun existsByEmail(email: String): Boolean
    fun findById(userId: UUID): User?
    fun findByEmail(email: String): User?
    fun findAll(): List<User>
    fun findByNameContaining(keyword: String): List<User>
}
