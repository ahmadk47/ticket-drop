package com.pdl.ticketdrop.usecase.auth

import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import com.pdl.ticketdrop.usecase.auth.response.LoginUseCaseRes

interface LoginUseCase {
    /** Throws InvalidCredentialsException for an unknown user or a wrong password (same message for both). */
    fun execute(request: LoginUseCaseReq): LoginUseCaseRes
}
