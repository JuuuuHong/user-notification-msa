package com.msa.user.domain.exception

import com.msa.user.domain.exception.constant.UserErrorCode

class UserNotFoundException(message: String) : UserException(message, UserErrorCode.USER_NOT_FOUND.status)
