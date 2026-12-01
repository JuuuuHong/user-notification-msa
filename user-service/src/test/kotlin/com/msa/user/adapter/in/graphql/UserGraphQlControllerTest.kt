package com.msa.user.adapter.`in`.graphql

import com.msa.user.adapter.`in`.graphql.exception.GraphQlExceptionResolver
import com.msa.user.application.port.inbound.GetUserQuery
import com.msa.user.application.port.inbound.RegisterUserCommand
import com.msa.user.application.port.inbound.RegisterUserUseCase
import com.msa.user.domain.exception.AlreadyExistEmailException
import com.msa.user.domain.exception.InvalidUserInputException
import com.msa.user.domain.exception.UserNotFoundException
import com.msa.user.domain.model.User
import com.ninjasquad.springmockk.MockkBean
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotContain
import io.mockk.every
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.graphql.GraphQlTest
import org.springframework.context.annotation.Import
import org.springframework.graphql.execution.ErrorType
import org.springframework.graphql.test.tester.GraphQlTester
import java.time.Instant
import java.util.*

@GraphQlTest(UserGraphQlController::class)
@Import(GraphQlExceptionResolver::class)
class UserGraphQlControllerTest {

    @Autowired
    private lateinit var graphQlTester: GraphQlTester

    @MockkBean
    private lateinit var registerUserUseCase: RegisterUserUseCase

    @MockkBean
    private lateinit var getUserQuery: GetUserQuery

    @Test
    @DisplayName("createUser Mutation으로 신규 유저를 등록할 수 있다")
    fun createUser() {
        val user = User(
            id = UUID.randomUUID(),
            name = "홍길동",
            email = "hong@example.com",
            createdAt = Instant.parse("2026-12-01T12:00:00Z")
        )
        every {
            registerUserUseCase.register(RegisterUserCommand(name = "홍길동", email = "hong@example.com"))
        } returns user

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
            .path("createUser.createdAt").entity(String::class.java).isEqualTo("2026-12-01T12:00:00Z")
    }

    @Test
    @DisplayName("중복 이메일로 createUser 호출 시 status 409와 code CONFLICT를 반환한다")
    fun createUserDuplicateEmail() {
        every {
            registerUserUseCase.register(RegisterUserCommand(name = "홍길동", email = "dup@example.com"))
        } throws AlreadyExistEmailException("이미 존재하는 이메일입니다. info : [ email = dup@example.com ]")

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
                errors[0].extensions["code"] shouldBe "CONFLICT"
            }
    }

    @Test
    @DisplayName("유효하지 않은 입력으로 createUser 호출 시 BAD_REQUEST(400) 에러를 반환한다")
    fun createUserInvalidInput() {
        every {
            registerUserUseCase.register(RegisterUserCommand(name = "홍길동", email = "bad-email"))
        } throws InvalidUserInputException("유효하지 않은 이메일 형식입니다. info : [ email = bad-email ]")

        graphQlTester.document(
            """
            mutation {
                createUser(request: { name: "홍길동", email: "bad-email" }) {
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
                errors[0].extensions["code"] shouldBe "INVALID_USER_INPUT"
            }
    }

    @Test
    @DisplayName("예상치 못한 런타임 예외는 INTERNAL_ERROR로 반환되며 내부 메시지를 노출하지 않는다")
    fun unexpectedExceptionHidesInternalMessage() {
        every { getUserQuery.findAll() } throws RuntimeException("db connection failed")

        graphQlTester.document(
            """
            query {
                users {
                    id
                }
            }
            """.trimIndent()
        )
            .execute()
            .errors()
            .satisfy { errors ->
                errors.size shouldBe 1
                errors[0].errorType shouldBe ErrorType.INTERNAL_ERROR
                (errors[0].message ?: "") shouldNotContain "db connection failed"
            }
    }

    @Test
    @DisplayName("user, userByEmail, users, usersByName Query로 유저를 조회할 수 있다")
    fun findUsersQueries() {
        val user = User(
            id = UUID.randomUUID(),
            name = "홍길동",
            email = "hong@example.com",
            createdAt = Instant.parse("2026-12-01T12:00:00Z")
        )
        every { getUserQuery.findById(user.id) } returns user
        every { getUserQuery.findByEmail("hong@example.com") } returns user
        every { getUserQuery.findAll() } returns listOf(user)
        every { getUserQuery.searchByName("길동") } returns listOf(user)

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
        every { getUserQuery.findById(unknownId) } throws
            UserNotFoundException("존재하지 않는 유저입니다. info : [ userId = $unknownId ]")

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
                errors[0].extensions["code"] shouldBe "USER_NOT_FOUND"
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
                errors[0].extensions["code"] shouldBe "INVALID_PARAMETER"
            }
    }
}
