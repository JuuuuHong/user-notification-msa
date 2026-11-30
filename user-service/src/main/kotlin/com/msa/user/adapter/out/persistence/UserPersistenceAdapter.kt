package com.msa.user.adapter.out.persistence

import com.msa.user.adapter.out.persistence.mapper.UserPersistenceMapper
import com.msa.user.adapter.out.persistence.repository.UserJpaRepository
import com.msa.user.application.port.outbound.LoadUserPort
import com.msa.user.application.port.outbound.SaveUserPort
import com.msa.user.domain.model.User
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component
import java.util.UUID

@Component
class UserPersistenceAdapter(
    private val userJpaRepository: UserJpaRepository,
    private val userPersistenceMapper: UserPersistenceMapper
) : SaveUserPort, LoadUserPort {

    override fun save(user: User): User {
        val entity = userPersistenceMapper.toEntity(user)
        val savedEntity = userJpaRepository.save(entity)
        return userPersistenceMapper.toDomain(savedEntity)
    }

    override fun existsByEmail(email: String): Boolean =
        userJpaRepository.existsByEmail(email)

    override fun findById(userId: UUID): User? =
        userJpaRepository.findByIdOrNull(userId)?.let(userPersistenceMapper::toDomain)

    override fun findByEmail(email: String): User? =
        userJpaRepository.findByEmail(email)?.let(userPersistenceMapper::toDomain)

    override fun findAll(): List<User> =
        userJpaRepository.findAll().map(userPersistenceMapper::toDomain)

    override fun findByNameContaining(keyword: String): List<User> =
        userJpaRepository.findAllByNameContainingIgnoreCase(keyword).map(userPersistenceMapper::toDomain)
}
