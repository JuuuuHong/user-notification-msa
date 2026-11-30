package com.msa.user.domain.exception

open class UserException(
    override val message: String,
    val status: Int
) : RuntimeException(message)
