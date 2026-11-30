package com.msa.user.domain.model

import com.msa.user.domain.exception.InvalidUserInputException
import java.time.Instant
import java.util.UUID

data class User(
    val id: UUID,
    val name: String,
    val email: String,
    val createdAt: Instant
) {
    init {
        validateName(name)
        validateEmail(email)
    }

    companion object {
        private val EMAIL_REGEX = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
        private const val MAX_NAME_LENGTH = 100
        private const val MAX_EMAIL_LENGTH = 255

        fun create(
            name: String,
            email: String,
            id: UUID = UUID.randomUUID(),
            createdAt: Instant = Instant.now()
        ): User = User(
            id = id,
            name = name.trim(),
            email = email.trim().lowercase(),
            createdAt = createdAt
        )

        private fun validateName(name: String) {
            if (name.isBlank()) {
                throw InvalidUserInputException("이름은 비어있을 수 없습니다. info : [ name = $name ]")
            }
            if (name.length > MAX_NAME_LENGTH) {
                throw InvalidUserInputException("이름 길이가 최대치를 초과했습니다. info : [ length = ${name.length}, max = $MAX_NAME_LENGTH ]")
            }
        }

        private fun validateEmail(email: String) {
            if (email.isBlank()) {
                throw InvalidUserInputException("이메일은 비어있을 수 없습니다. info : [ email = $email ]")
            }
            if (email.length > MAX_EMAIL_LENGTH || !email.matches(EMAIL_REGEX)) {
                throw InvalidUserInputException("유효하지 않은 이메일 형식입니다. info : [ email = $email ]")
            }
        }
    }
}
