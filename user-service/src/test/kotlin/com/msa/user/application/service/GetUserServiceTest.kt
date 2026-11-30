package com.msa.user.application.service

import com.msa.user.application.port.outbound.LoadUserPort
import com.msa.user.domain.exception.UserNotFoundException
import com.msa.user.domain.model.User
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.util.UUID

class GetUserServiceTest : BehaviorSpec({
    isolationMode = IsolationMode.InstancePerLeaf

    val loadUserPort = mockk<LoadUserPort>()
    val getUserService = GetUserService(loadUserPort = loadUserPort)

    Given("존재하는 유저 ID가 주어졌을 때") {
        val user = User.create(name = "홍길동", email = "hong@example.com")
        every { loadUserPort.findById(user.id) } returns user

        When("findById를 호출하면") {
            val result = getUserService.findById(user.id)

            Then("해당 유저를 반환한다") {
                result shouldBe user
            }
        }
    }

    Given("존재하지 않는 유저 ID가 주어졌을 때") {
        val unknownId = UUID.randomUUID()
        every { loadUserPort.findById(unknownId) } returns null

        When("findById를 호출하면") {
            Then("UserNotFoundException이 발생한다") {
                val exception = shouldThrow<UserNotFoundException> {
                    getUserService.findById(unknownId)
                }
                exception.status shouldBe 404
            }
        }
    }

    Given("정규화되지 않은 이메일로 조회할 때") {
        val user = User.create(name = "홍길동", email = "hong@example.com")
        every { loadUserPort.findByEmail("hong@example.com") } returns user

        When("findByEmail을 호출하면") {
            val result = getUserService.findByEmail("  HONG@Example.COM ")

            Then("소문자/trim 정규화 후 조회된 유저를 반환한다") {
                result shouldBe user
                verify(exactly = 1) { loadUserPort.findByEmail("hong@example.com") }
            }
        }
    }

    Given("존재하지 않는 이메일로 조회할 때") {
        every { loadUserPort.findByEmail("none@example.com") } returns null

        When("findByEmail을 호출하면") {
            Then("UserNotFoundException이 발생한다") {
                val exception = shouldThrow<UserNotFoundException> {
                    getUserService.findByEmail("none@example.com")
                }
                exception.status shouldBe 404
            }
        }
    }

    Given("전체 유저 목록 조회 시") {
        val users = listOf(
            User.create(name = "홍길동", email = "hong@example.com"),
            User.create(name = "김철수", email = "kim@example.com")
        )
        every { loadUserPort.findAll() } returns users

        When("findAll을 호출하면") {
            val result = getUserService.findAll()

            Then("모든 유저 목록을 반환한다") {
                result shouldContainExactly users
            }
        }
    }

    Given("이름 검색 키워드가 주어졌을 때") {
        val user = User.create(name = "홍길동", email = "hong@example.com")
        every { loadUserPort.findByNameContaining("길동") } returns listOf(user)

        When("앞뒤 공백이 포함된 키워드로 searchByName을 호출하면") {
            val result = getUserService.searchByName("  길동  ")

            Then("trim된 키워드로 검색 결과를 반환한다") {
                result shouldContainExactly listOf(user)
            }
        }

        When("빈 키워드로 searchByName을 호출하면") {
            val result = getUserService.searchByName("   ")

            Then("포트를 호출하지 않고 빈 리스트를 반환한다") {
                result.shouldBeEmpty()
                verify(exactly = 0) { loadUserPort.findByNameContaining(any()) }
            }
        }
    }
})
