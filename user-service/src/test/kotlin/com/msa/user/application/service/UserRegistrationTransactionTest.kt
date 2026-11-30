package com.msa.user.application.service

import com.msa.user.adapter.out.persistence.repository.UserJpaRepository
import com.msa.user.application.port.inbound.RegisterUserCommand
import com.msa.user.application.port.inbound.RegisterUserUseCase
import com.msa.user.application.port.outbound.PublishUserEventPort
import com.msa.user.domain.event.UserCreatedEvent
import com.msa.user.domain.exception.AlreadyExistEmailException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.reset
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate

@SpringBootTest
@ActiveProfiles("test")
class UserRegistrationTransactionTest {

    @Autowired
    private lateinit var registerUserUseCase: RegisterUserUseCase

    @Autowired
    private lateinit var userJpaRepository: UserJpaRepository

    @Autowired
    private lateinit var transactionManager: PlatformTransactionManager

    @MockitoBean
    private lateinit var publishUserEventPort: PublishUserEventPort

    @BeforeEach
    fun setUp() {
        userJpaRepository.deleteAll()
        reset(publishUserEventPort)
    }

    @Test
    @DisplayName("DB 트랜잭션 커밋이 완료된 이후에만 RabbitMQ 발행 포트가 호출된다")
    fun publishesEventOnlyAfterDbCommit() {
        val publishedEvents = mutableListOf<UserCreatedEvent>()
        var visibleInNewTransactionAtPublishTime = false

        val readInNewTx = TransactionTemplate(transactionManager).apply {
            propagationBehavior = TransactionDefinition.PROPAGATION_REQUIRES_NEW
            isReadOnly = true
        }

        doAnswer { invocation ->
            val event = invocation.getArgument<UserCreatedEvent>(0)
            publishedEvents.add(event)
            visibleInNewTransactionAtPublishTime = readInNewTx.execute {
                userJpaRepository.existsByEmail(event.email)
            } == true
            null
        }.`when`(publishUserEventPort).publishUserCreated(anyNonNull())

        val savedUser = registerUserUseCase.register(
            RegisterUserCommand(name = "홍길동", email = "commit@example.com")
        )

        userJpaRepository.existsByEmail("commit@example.com") shouldBe true
        publishedEvents.size shouldBe 1
        publishedEvents[0].userId shouldBe savedUser.id
        publishedEvents[0].name shouldBe "홍길동"
        publishedEvents[0].email shouldBe "commit@example.com"
        visibleInNewTransactionAtPublishTime shouldBe true
    }

    @Test
    @DisplayName("이메일 중복 예외 발생 시 DB에 추가 저장되지 않고 MQ 발행도 호출되지 않는다")
    fun doesNotPublishOnDuplicateEmail() {
        registerUserUseCase.register(
            RegisterUserCommand(name = "기존유저", email = "dup@example.com")
        )
        reset(publishUserEventPort)

        shouldThrow<AlreadyExistEmailException> {
            registerUserUseCase.register(
                RegisterUserCommand(name = "중복유저", email = "dup@example.com")
            )
        }

        userJpaRepository.count() shouldBe 1L
        verifyNoInteractions(publishUserEventPort)
    }

    @Test
    @DisplayName("트랜잭션이 롤백되면 저장이 취소되고 AFTER_COMMIT 이벤트 발행도 수행되지 않는다")
    fun doesNotPublishWhenTransactionRollsBack() {
        val rollbackTx = TransactionTemplate(transactionManager)

        rollbackTx.executeWithoutResult { status ->
            registerUserUseCase.register(
                RegisterUserCommand(name = "롤백유저", email = "rollback@example.com")
            )
            status.setRollbackOnly()
        }

        userJpaRepository.existsByEmail("rollback@example.com") shouldBe false
        verifyNoInteractions(publishUserEventPort)
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> anyNonNull(): T {
        org.mockito.Mockito.any<T>()
        return null as T
    }
}
