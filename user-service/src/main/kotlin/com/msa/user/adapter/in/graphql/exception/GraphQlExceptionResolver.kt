package com.msa.user.adapter.`in`.graphql.exception

import com.msa.user.domain.exception.AlreadyExistEmailException
import com.msa.user.domain.exception.InvalidUserInputException
import com.msa.user.domain.exception.UserException
import com.msa.user.domain.exception.UserNotFoundException
import graphql.GraphQLError
import graphql.GraphqlErrorBuilder
import graphql.schema.DataFetchingEnvironment
import org.springframework.core.convert.ConversionFailedException
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter
import org.springframework.graphql.execution.ErrorType
import org.springframework.stereotype.Component
import org.springframework.validation.BindException

@Component
class GraphQlExceptionResolver : DataFetcherExceptionResolverAdapter() {

    override fun resolveToSingleError(ex: Throwable, env: DataFetchingEnvironment): GraphQLError? {
        return when (ex) {
            is UserException -> resolveUserException(ex, env)
            is BindException, is ConversionFailedException -> GraphqlErrorBuilder.newError(env)
                .errorType(ErrorType.BAD_REQUEST)
                .message("유효하지 않은 요청 파라미터입니다. info : [ reason = ${ex.message} ]")
                .extensions(mapOf("status" to 400, "code" to "INVALID_PARAMETER"))
                .build()
            else -> null
        }
    }

    private fun resolveUserException(ex: UserException, env: DataFetchingEnvironment): GraphQLError {
        val (errorType, code) = when (ex) {
            is InvalidUserInputException -> ErrorType.BAD_REQUEST to "INVALID_USER_INPUT"
            is UserNotFoundException -> ErrorType.NOT_FOUND to "USER_NOT_FOUND"
            is AlreadyExistEmailException -> ErrorType.BAD_REQUEST to "CONFLICT"
            else -> ErrorType.INTERNAL_ERROR to "INTERNAL_ERROR"
        }

        return GraphqlErrorBuilder.newError(env)
            .errorType(errorType)
            .message(ex.message)
            .extensions(mapOf("status" to ex.status, "code" to code))
            .build()
    }
}
