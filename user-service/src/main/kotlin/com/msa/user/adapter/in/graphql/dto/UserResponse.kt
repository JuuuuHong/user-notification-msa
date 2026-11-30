package com.msa.user.adapter.`in`.graphql.dto

import com.msa.user.domain.model.User

data class UserResponse(
    val id: String,
    val name: String,
    val email: String,
    val createdAt: String
) {
    companion object {
        fun from(user: User): UserResponse =
            UserResponse(
                id = user.id.toString(),
                name = user.name,
                email = user.email,
                createdAt = user.createdAt.toString()
            )
    }
}
