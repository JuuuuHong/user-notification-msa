package com.msa.user.adapter.out.persistence.mapper

import com.msa.user.adapter.out.persistence.entity.UserJpaEntity
import com.msa.user.domain.model.User
import org.springframework.stereotype.Component

@Component
class UserPersistenceMapper {

    fun toEntity(user: User): UserJpaEntity =
        UserJpaEntity(
            id = user.id,
            name = user.name,
            email = user.email,
            createdAt = user.createdAt
        )

    fun toDomain(entity: UserJpaEntity): User =
        User(
            id = entity.id,
            name = entity.name,
            email = entity.email,
            createdAt = entity.createdAt
        )
}
