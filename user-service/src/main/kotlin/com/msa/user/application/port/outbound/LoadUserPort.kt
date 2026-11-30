package com.msa.user.application.port.outbound

interface LoadUserPort {
    fun existsByEmail(email: String): Boolean
}
