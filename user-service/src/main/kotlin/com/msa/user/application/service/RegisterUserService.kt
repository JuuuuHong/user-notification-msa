package com.msa.user.application.service

import com.msa.user.application.port.inbound.RegisterUserCommand
import com.msa.user.application.port.inbound.RegisterUserUseCase
import com.msa.user.application.port.outbound.LoadUserPort
import com.msa.user.application.port.outbound.PublishDomainEventPort
import com.msa.user.application.port.outbound.SaveUserPort
import com.msa.user.domain.event.UserCreatedEvent
import com.msa.user.domain.exception.AlreadyExistEmailException
import com.msa.user.domain.model.User
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(rollbackFor = [Exception::class])
class RegisterUserService(
    private val loadUserPort: LoadUserPort,
    private val saveUserPort: SaveUserPort,
    private val publishDomainEventPort: PublishDomainEventPort
) : RegisterUserUseCase {

    override fun register(command: RegisterUserCommand): User {
        val user = User.create(
            name = command.name,
            email = command.email
        )

        if (loadUserPort.existsByEmail(user.email)) {
            throw AlreadyExistEmailException("이미 존재하는 이메일입니다. info : [ email = ${user.email} ]")
        }

        val savedUser = saveUserPort.save(user)
        publishDomainEventPort.publish(UserCreatedEvent.from(savedUser))

        return savedUser
    }
}
