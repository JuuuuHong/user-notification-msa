package com.msa.user.adapter.`in`.graphql

import com.msa.user.adapter.`in`.graphql.exception.GraphQlExceptionResolver
import com.msa.user.application.port.inbound.GetUserQuery
import com.msa.user.application.port.inbound.RegisterUserCommand
import com.msa.user.application.port.inbound.RegisterUserUseCase
import com.msa.user.domain.exception.AlreadyExistEmailException
import com.msa.user.domain.exception.UserNotFoundException
import com.msa.user.domain.model.User
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.graphql.GraphQlTest
import org.springframework.context.annotation.Import
import org.springframework.graphql.execution.ErrorType
import org.springframework.graphql.test.tester.GraphQlTester
import org.springframework.test.context.bean.override.mockito.MockitoBean
import java.time.Instant
import java.util.UUID

@GraphQlTest(UserGraphQlController::class)
@Import(GraphQlExceptionResolver::class)
class UserGraphQlControllerTest {

    @Autowired
    private lateinit var graphQlTester: GraphQlTester

    @MockitoBean
    private lateinit var registerUserUseCase: RegisterUserUseCase

    @MockitoBean
    private lateinit var getUserQuery: GetUserQuery

    @Test
    @DisplayName("createUser Mutation으로 신규 유저를 등록할 수 있다")
    fun createUser() {
        val user = User(
            id = UUID.randomUUID(),
            name = "홍길동",
            email = "hong@example.com",
            createdAt = Instant.parse("2026-11-30T15:00:00Z")
        )
        `when`(
            registerUserUseCase.register(
                RegisterUserCommand(name = "홍길동", email = "hong@example.com")
            )
        ).thenReturn(user)

        graphQlTester.document(
            """
            mutation {
                createUser(request: { name: "홍길동", email: "hong@example.com" }) {
                    id
                    name
                    email
                    createdAt
                }
            }
            """.trimIndent()
        )
            .execute()
            .path("createUser.id").entity(String::class.java).isEqualTo(user.id.toString())
            .path("createUser.name").entity(String::class.java).isEqualTo("홍길동")
            .path("createUser.email").entity(String::class.java).isEqualTo("hong@example.com")
            .path("createUser.createdAt").entity(String::class.java).isEqualTo("2026-11-30T15:00:00Z")
    }

    @Test
    @DisplayName("중복 이메일로 createUser 호출 시 409 status가 포함된 에러를 반환한다")
    fun createUserDuplicateEmail() {
        `when`(
            registerUserUseCase.register(
                RegisterUserCommand(name = "홍길동", email = "dup@example.com")
            )
        ).thenThrow(AlreadyExistEmailException("이미 존재하는 이메일입니다. info : [ email = dup@example.com ]"))

        graphQlTester.document(
            """
            mutation {
                createUser(request: { name: "홍길동", email: "dup@example.com" }) {
                    id
                }
            }
            """.trimIndent()
        )
            .execute()
            .errors()
            .satisfy { errors ->
                errors.size shouldBe 1
                errors[0].errorType shouldBe ErrorType.BAD_REQUEST
                errors[0].extensions["status"] shouldBe 409
            }
    }

    @Test
    @DisplayName("user, userByEmail, users, usersByName Query로 유저를 조회할 수 있다")
    fun findUsersQueries() {
        val user = User(
            id = UUID.randomUUID(),
            name = "홍길동",
            email = "hong@example.com",
            createdAt = Instant.parse("2026-11-30T15:00:00Z")
        )
        `when`(getUserQuery.findById(user.id)).thenReturn(user)
        `when`(getUserQuery.findByEmail("hong@example.com")).thenReturn(user)
        `when`(getUserQuery.findAll()).thenReturn(listOf(user))
        `when`(getUserQuery.searchByName("길동")).thenReturn(listOf(user))

        graphQlTester.document(
            """
            query {
                user(id: "${user.id}") { id name email }
                userByEmail(email: "hong@example.com") { id name email }
                users { id name email }
                usersByName(keyword: "길동") { id name email }
            }
            """.trimIndent()
        )
            .execute()
            .path("user.id").entity(String::class.java).isEqualTo(user.id.toString())
            .path("userByEmail.email").entity(String::class.java).isEqualTo("hong@example.com")
            .path("users[0].name").entity(String::class.java).isEqualTo("홍길동")
            .path("usersByName[0].name").entity(String::class.java).isEqualTo("홍길동")
    }

    @Test
    @DisplayName("존재하지 않는 유저 조회 시 NOT_FOUND(404) 에러를 반환한다")
    fun findUserNotFound() {
        val unknownId = UUID.randomUUID()
        `when`(getUserQuery.findById(unknownId))
            .thenThrow(UserNotFoundException("존재하지 않는 유저입니다. info : [ userId = $unknownId ]"))

        graphQlTester.document(
            """
            query {
                user(id: "$unknownId") {
                    id
                }
            }
            """.trimIndent()
        )
            .execute()
            .errors()
            .satisfy { errors ->
                errors.size shouldBe 1
                errors[0].errorType shouldBe ErrorType.NOT_FOUND
                errors[0].extensions["status"] shouldBe 404
            }
    }

    @Test
    @DisplayName("잘못된 UUID 형식으로 조회 시 BAD_REQUEST(400) 에러를 반환한다")
    fun findUserInvalidUuid() {
        graphQlTester.document(
            """
            query {
                user(id: "not-a-uuid") {
                    id
                }
            }
            """.trimIndent()
        )
            .execute()
            .errors()
            .satisfy { errors ->
                errors.size shouldBe 1
                errors[0].errorType shouldBe ErrorType.BAD_REQUEST
                errors[0].extensions["status"] shouldBe 400
            }
    }
}
