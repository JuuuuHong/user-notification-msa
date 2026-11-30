package com.msa.user.application.service

import com.msa.user.application.port.inbound.GetUserQuery
import com.msa.user.application.port.outbound.LoadUserPort
import com.msa.user.domain.exception.UserNotFoundException
import com.msa.user.domain.model.User
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
@Transactional(readOnly = true)
class GetUserService(
    private val loadUserPort: LoadUserPort
) : GetUserQuery {

    override fun findById(userId: UUID): User =
        loadUserPort.findById(userId)
            ?: throw UserNotFoundException("존재하지 않는 유저입니다. info : [ userId = $userId ]")

    override fun findByEmail(email: String): User {
        val normalizedEmail = User.normalizeEmail(email)
        return loadUserPort.findByEmail(normalizedEmail)
            ?: throw UserNotFoundException("존재하지 않는 유저입니다. info : [ email = $normalizedEmail ]")
    }

    override fun findAll(): List<User> = loadUserPort.findAll()

    override fun searchByName(keyword: String): List<User> {
        if (keyword.isBlank()) {
            return emptyList()
        }

        return loadUserPort.findByNameContaining(keyword.trim())
    }
}
