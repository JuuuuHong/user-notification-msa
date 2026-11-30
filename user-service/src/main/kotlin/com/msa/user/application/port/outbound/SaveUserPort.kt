package com.msa.user.application.port.outbound

import com.msa.user.domain.model.User

interface SaveUserPort {
    fun save(user: User): User
}
