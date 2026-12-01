package com.msa.user.application.service

import com.msa.user.adapter.out.persistence.repository.UserJpaRepository
import com.msa.user.application.port.inbound.RegisterUserCommand
import com.msa.user.application.port.inbound.RegisterUserUseCase
import com.msa.user.application.port.outbound.PublishUserEventPort
import com.msa.user.domain.event.UserCreatedEvent
import com.msa.user.domain.exception.AlreadyExistEmailException
import com.ninjasquad.springmockk.MockkBean
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.mockk.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.support.TransactionTemplate
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

@SpringBootTest
@ActiveProfiles("test")
class UserRegistrationTransactionTest {

    @Autowired
    private lateinit var registerUserUseCase: RegisterUserUseCase

    @Autowired
    private lateinit var userJpaRepository: UserJpaRepository

    @Autowired
    private lateinit var transactionManager: PlatformTransactionManager

    @MockkBean
    private lateinit var publishUserEventPort: PublishUserEventPort

    @BeforeEach
    fun setUp() {
        userJpaRepository.deleteAll()
        clearMocks(publishUserEventPort)
        every { publishUserEventPort.publishUserCreated(any()) } just runs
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

        every { publishUserEventPort.publishUserCreated(any()) } answers {
            val event = firstArg<UserCreatedEvent>()
            publishedEvents.add(event)
            visibleInNewTransactionAtPublishTime = readInNewTx.execute {
                userJpaRepository.existsByEmail(event.email)
            } == true
        }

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
        clearMocks(publishUserEventPort)
        every { publishUserEventPort.publishUserCreated(any()) } just runs

        shouldThrow<AlreadyExistEmailException> {
            registerUserUseCase.register(
                RegisterUserCommand(name = "중복유저", email = "dup@example.com")
            )
        }

        userJpaRepository.count() shouldBe 1L
        verify(exactly = 0) { publishUserEventPort.publishUserCreated(any()) }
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
        verify(exactly = 0) { publishUserEventPort.publishUserCreated(any()) }
    }

    @Test
    @DisplayName("동일 이메일로 동시 가입 요청 시 1건만 성공하고 나머지는 AlreadyExistEmailException으로 실패한다")
    fun handlesConcurrentDuplicateRegistrationsAsConflict() {
        val threadCount = 10
        val executor = Executors.newFixedThreadPool(threadCount)
        val readyLatch = CountDownLatch(threadCount)
        val startLatch = CountDownLatch(1)
        val doneLatch = CountDownLatch(threadCount)

        val successCount = AtomicInteger(0)
        val conflictCount = AtomicInteger(0)
        val unexpectedErrors = CopyOnWriteArrayList<Throwable>()
        val publishedEvents = CopyOnWriteArrayList<UserCreatedEvent>()

        every { publishUserEventPort.publishUserCreated(any()) } answers {
            publishedEvents.add(firstArg())
        }

        repeat(threadCount) { idx ->
            executor.submit {
                readyLatch.countDown()
                startLatch.await()
                try {
                    registerUserUseCase.register(
                        RegisterUserCommand(name = "동시유저$idx", email = "race@example.com")
                    )
                    successCount.incrementAndGet()
                } catch (e: AlreadyExistEmailException) {
                    conflictCount.incrementAndGet()
                } catch (e: Throwable) {
                    unexpectedErrors.add(e)
                } finally {
                    doneLatch.countDown()
                }
            }
        }

        readyLatch.await()
        startLatch.countDown()
        doneLatch.await()
        executor.shutdown()

        unexpectedErrors shouldBe emptyList()
        successCount.get() shouldBe 1
        conflictCount.get() shouldBe threadCount - 1
        userJpaRepository.count() shouldBe 1L
        publishedEvents.size shouldBe 1
    }
}
