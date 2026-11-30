package com.msa.user.adapter.`in`.graphql

import com.msa.user.adapter.`in`.graphql.dto.CreateUserRequest
import com.msa.user.adapter.`in`.graphql.dto.UserResponse
import com.msa.user.application.port.inbound.GetUserQuery
import com.msa.user.application.port.inbound.RegisterUserCommand
import com.msa.user.application.port.inbound.RegisterUserUseCase
import org.springframework.graphql.data.method.annotation.Argument
import org.springframework.graphql.data.method.annotation.MutationMapping
import org.springframework.graphql.data.method.annotation.QueryMapping
import org.springframework.stereotype.Controller
import java.util.UUID

@Controller
class UserGraphQlController(
    private val registerUserUseCase: RegisterUserUseCase,
    private val getUserQuery: GetUserQuery
) {

    @MutationMapping
    fun createUser(@Argument request: CreateUserRequest): UserResponse {
        val user = registerUserUseCase.register(
            RegisterUserCommand(
                name = request.name,
                email = request.email
            )
        )
        return UserResponse.from(user)
    }

    @QueryMapping
    fun user(@Argument id: UUID): UserResponse =
        UserResponse.from(getUserQuery.findById(id))

    @QueryMapping
    fun userByEmail(@Argument email: String): UserResponse =
        UserResponse.from(getUserQuery.findByEmail(email))

    @QueryMapping
    fun users(): List<UserResponse> =
        getUserQuery.findAll().map(UserResponse::from)

    @QueryMapping
    fun usersByName(@Argument keyword: String): List<UserResponse> =
        getUserQuery.searchByName(keyword).map(UserResponse::from)
}
