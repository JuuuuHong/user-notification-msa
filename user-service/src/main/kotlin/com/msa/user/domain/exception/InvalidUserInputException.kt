package com.msa.user.domain.exception

import com.msa.user.domain.exception.constant.UserErrorCode

class InvalidUserInputException(message: String) : UserException(message, UserErrorCode.INVALID_USER_INPUT.status)
