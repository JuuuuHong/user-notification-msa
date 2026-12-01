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

    Given("이름 길이 경계값이 주어졌을 때") {
        val maxValidName = "a".repeat(100)
        val overMaxName = "a".repeat(101)

        When("정확히 100자로 User.create를 호출하면") {
            val user = User.create(name = maxValidName, email = "user@example.com")

            Then("정상 생성된다") {
                user.name.length shouldBe 100
            }
        }

        When("101자로 User.create를 호출하면") {
            Then("InvalidUserInputException이 발생한다") {
                val exception = shouldThrow<InvalidUserInputException> {
                    User.create(name = overMaxName, email = "user@example.com")
                }
                exception.status shouldBe 400
            }
        }
    }

    Given("이메일 형식 및 길이 경계값이 주어졌을 때") {
        val maxValidEmail = "${"a".repeat(243)}@example.com"
        val overMaxEmail = "${"a".repeat(244)}@example.com"

        When("정확히 255자 이메일로 User.create를 호출하면") {
            val user = User.create(name = "홍길동", email = maxValidEmail)

            Then("정상 생성된다") {
                user.email.length shouldBe 255
            }
        }

        When("256자 이메일로 User.create를 호출하면") {
            Then("InvalidUserInputException이 발생한다") {
                val exception = shouldThrow<InvalidUserInputException> {
                    User.create(name = "홍길동", email = overMaxEmail)
                }
                exception.status shouldBe 400
            }
        }

        When("잘못된 형식으로 User.create를 호출하면") {
            Then("InvalidUserInputException이 발생한다") {
                val exception = shouldThrow<InvalidUserInputException> {
                    User.create(name = "홍길동", email = "invalid-email")
                }
                exception.status shouldBe 400
            }
        }
    }
})
