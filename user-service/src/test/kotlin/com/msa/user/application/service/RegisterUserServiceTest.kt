package com.msa.user.application.service

import com.msa.user.application.port.inbound.RegisterUserCommand
import com.msa.user.application.port.outbound.LoadUserPort
import com.msa.user.application.port.outbound.PublishDomainEventPort
import com.msa.user.application.port.outbound.SaveUserPort
import com.msa.user.domain.event.UserCreatedEvent
import com.msa.user.domain.exception.AlreadyExistEmailException
import com.msa.user.domain.exception.InvalidUserInputException
import com.msa.user.domain.model.User
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify
import io.mockk.verifyOrder

class RegisterUserServiceTest : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerLeaf

    val loadUserPort = mockk<LoadUserPort>()
    val saveUserPort = mockk<SaveUserPort>()
    val publishDomainEventPort = mockk<PublishDomainEventPort>()
    val registerUserService = RegisterUserService(
        loadUserPort = loadUserPort,
        saveUserPort = saveUserPort,
        publishDomainEventPort = publishDomainEventPort
    )

    Given("유효하고 중복되지 않은 가입 요청이 주어졌을 때") {
        val command = RegisterUserCommand(
            name = "홍길동",
            email = "Hong@Example.com"
        )
        val eventSlot = slot<UserCreatedEvent>()

        every { loadUserPort.existsByEmail("hong@example.com") } returns false
        every { saveUserPort.save(any()) } answers { firstArg<User>() }
        every { publishDomainEventPort.publish(capture(eventSlot)) } just runs

        When("register를 호출하면") {
            val savedUser = registerUserService.register(command)

            Then("저장 이후 도메인 이벤트가 순서대로 발행된다") {
                savedUser.name shouldBe "홍길동"
                savedUser.email shouldBe "hong@example.com"

                verifyOrder {
                    loadUserPort.existsByEmail("hong@example.com")
                    saveUserPort.save(any())
                    publishDomainEventPort.publish(any())
                }

                eventSlot.captured.userId shouldBe savedUser.id
                eventSlot.captured.name shouldBe savedUser.name
                eventSlot.captured.email shouldBe savedUser.email
            }
        }
    }

    Given("이미 존재하는 이메일로 가입 요청이 주어졌을 때") {
        val command = RegisterUserCommand(
            name = "홍길동",
            email = "duplicate@example.com"
        )

        every { loadUserPort.existsByEmail("duplicate@example.com") } returns true

        When("register를 호출하면") {
            Then("AlreadyExistEmailException이 발생하고 저장과 이벤트 발행이 수행되지 않는다") {
                val exception = shouldThrow<AlreadyExistEmailException> {
                    registerUserService.register(command)
                }

                exception.status shouldBe 409
                verify(exactly = 0) { saveUserPort.save(any()) }
                verify(exactly = 0) { publishDomainEventPort.publish(any()) }
            }
        }
    }

    Given("형식이 잘못된 이메일로 가입 요청이 주어졌을 때") {
        val command = RegisterUserCommand(
            name = "홍길동",
            email = "wrong-format"
        )

        When("register를 호출하면") {
            Then("InvalidUserInputException이 발생하고 포트가 호출되지 않는다") {
                shouldThrow<InvalidUserInputException> {
                    registerUserService.register(command)
                }

                verify(exactly = 0) { loadUserPort.existsByEmail(any()) }
                verify(exactly = 0) { saveUserPort.save(any()) }
                verify(exactly = 0) { publishDomainEventPort.publish(any()) }
            }
        }
    }
})
