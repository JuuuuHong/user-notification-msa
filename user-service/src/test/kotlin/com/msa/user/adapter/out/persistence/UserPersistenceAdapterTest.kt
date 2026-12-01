package com.msa.user.adapter.out.persistence

import com.msa.user.adapter.out.persistence.config.JpaAuditingConfig
import com.msa.user.adapter.out.persistence.mapper.UserPersistenceMapper
import com.msa.user.domain.exception.AlreadyExistEmailException
import com.msa.user.domain.model.User
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import java.time.Instant
import java.util.UUID

@DataJpaTest
@Import(UserPersistenceAdapter::class, UserPersistenceMapper::class, JpaAuditingConfig::class)
@ActiveProfiles("test")
class UserPersistenceAdapterTest {

    @Autowired
    private lateinit var userPersistenceAdapter: UserPersistenceAdapter

    @Test
    @DisplayName("BINARY(16) UUID와 도메인 createdAt을 보존하여 저장하고 조회할 수 있다")
    fun saveAndLoadUser() {
        val createdAt = Instant.parse("2026-11-30T15:00:00Z")
        val user = User(
            id = UUID.randomUUID(),
            name = "홍길동",
            email = "hong@example.com",
            createdAt = createdAt
        )

        val saved = userPersistenceAdapter.save(user)
        val foundById = userPersistenceAdapter.findById(user.id)
        val foundByEmail = userPersistenceAdapter.findByEmail("hong@example.com")
        val searched = userPersistenceAdapter.findByNameContaining("길동")

        saved shouldBe user
        foundById shouldBe user
        foundByEmail shouldBe user
        searched shouldHaveSize 1
        searched[0].id shouldBe user.id
    }

    @Test
    @DisplayName("중복 이메일 저장 시 DataIntegrityViolationException을 AlreadyExistEmailException으로 변환한다")
    fun translatesDuplicateEmailConstraintViolation() {
        val first = User.create(name = "유저1", email = "same@example.com")
        val second = User.create(name = "유저2", email = "same@example.com")

        userPersistenceAdapter.save(first)

        val exception = shouldThrow<AlreadyExistEmailException> {
            userPersistenceAdapter.save(second)
        }
        exception.status shouldBe 409
    }
}
