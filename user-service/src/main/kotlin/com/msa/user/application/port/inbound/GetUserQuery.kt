package com.msa.user.application.port.inbound

import com.msa.user.domain.model.User
import java.util.UUID

interface GetUserQuery {
    fun findById(userId: UUID): User
    fun findByEmail(email: String): User
    fun findAll(): List<User>
    fun searchByName(keyword: String): List<User>
}
