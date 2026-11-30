package com.msa.user.application.port.inbound

import com.msa.user.domain.model.User

interface RegisterUserUseCase {
    fun register(command: RegisterUserCommand): User
}

data class RegisterUserCommand(
    val name: String,
    val email: String
)
