package com.msa.user.domain.exception

import com.msa.user.domain.exception.constant.UserErrorCode

class AlreadyExistEmailException(message: String) : UserException(message, UserErrorCode.ALREADY_EXIST_EMAIL.status)
