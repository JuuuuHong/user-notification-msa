package com.msa.user.adapter.out.persistence.entity

import jakarta.persistence.Column
import jakarta.persistence.Id
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Transient
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.proxy.HibernateProxy
import org.hibernate.type.SqlTypes
import org.springframework.data.domain.Persistable
import java.time.Instant
import java.util.Objects
import java.util.UUID

@MappedSuperclass
abstract class BaseUUIDEntity(
    @Id
    @JdbcTypeCode(SqlTypes.BINARY)
    @Column(columnDefinition = "BINARY(16)", nullable = false)
    @get:JvmName("getIdentifier")
    open var id: UUID,
    createdAt: Instant = Instant.now(),
    modifiedAt: Instant = createdAt
) : BaseTimeEntity(createdAt, modifiedAt), Persistable<UUID> {

    @Transient
    private var persisted: Boolean = false

    override fun getId(): UUID = id

    override fun isNew(): Boolean = !persisted

    @PostPersist
    @PostLoad
    protected fun markPersisted() {
        persisted = true
    }

    override fun equals(other: Any?): Boolean {
        if (other == null) {
            return false
        }

        if (other !is HibernateProxy && this::class != other::class) {
            return false
        }

        return id == if (other is HibernateProxy) {
            other.hibernateLazyInitializer.identifier
        } else {
            (other as BaseUUIDEntity).id
        }
    }

    override fun hashCode(): Int = Objects.hashCode(id)
}
