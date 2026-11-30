package com.msa.user.domain.model

import com.msa.user.domain.exception.InvalidUserInputException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe

class UserTest : BehaviorSpec({

    Given("유효한 이름과 이메일이 주어졌을 때") {
        val name = "  홍길동  "
        val email = "  Hong.GilDong@Example.COM  "

        When("User.create를 호출하면") {
            val user = User.create(name = name, email = email)

            Then("이름 공백이 제거되고 이메일이 소문자로 정규화된다") {
                user.name shouldBe "홍길동"
                user.email shouldBe "hong.gildong@example.com"
            }
        }
    }

    Given("비어 있는 이름이 주어졌을 때") {
        When("User.create를 호출하면") {
            Then("InvalidUserInputException이 발생한다") {
                val exception = shouldThrow<InvalidUserInputException> {
                    User.create(name = "   ", email = "user@example.com")
                }
                exception.status shouldBe 400
            }
        }
    }

    Given("최대 길이를 초과한 이름이 주어졌을 때") {
        val longName = "a".repeat(101)

        When("User.create를 호출하면") {
            Then("InvalidUserInputException이 발생한다") {
                val exception = shouldThrow<InvalidUserInputException> {
                    User.create(name = longName, email = "user@example.com")
                }
                exception.status shouldBe 400
            }
        }
    }

    Given("형식이 잘못된 이메일이 주어졌을 때") {
        When("User.create를 호출하면") {
            Then("InvalidUserInputException이 발생한다") {
                val exception = shouldThrow<InvalidUserInputException> {
                    User.create(name = "홍길동", email = "invalid-email")
                }
                exception.status shouldBe 400
            }
        }
    }
})
