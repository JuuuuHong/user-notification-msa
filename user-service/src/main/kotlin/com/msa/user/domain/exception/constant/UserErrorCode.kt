package com.msa.user.domain.exception.constant

enum class UserErrorCode(
    val status: Int
) {
    INVALID_USER_INPUT(400),
    USER_NOT_FOUND(404),
    ALREADY_EXIST_EMAIL(409)
}
