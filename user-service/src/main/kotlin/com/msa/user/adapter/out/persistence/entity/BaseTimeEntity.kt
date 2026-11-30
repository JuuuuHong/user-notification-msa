package com.msa.user.adapter.out.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.EntityListeners
import jakarta.persistence.MappedSuperclass
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import java.time.Instant

@MappedSuperclass
@EntityListeners(AuditingEntityListener::class)
abstract class BaseTimeEntity(
    createdAt: Instant = Instant.now(),
    modifiedAt: Instant = createdAt
) {
    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "DATETIME(6)")
    var createdAt: Instant = createdAt
        protected set

    @LastModifiedDate
    @Column(name = "modified_at", nullable = false, columnDefinition = "DATETIME(6)")
    var modifiedAt: Instant = modifiedAt
        protected set
}
