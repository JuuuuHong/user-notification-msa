package com.msa.user.domain.exception.constant

enum class UserErrorCode(
    val status: Int
) {
    INVALID_USER_INPUT(400),
    ALREADY_EXIST_EMAIL(409)
}
