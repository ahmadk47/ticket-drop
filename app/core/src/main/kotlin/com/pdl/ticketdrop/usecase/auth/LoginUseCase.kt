package com.pdl.ticketdrop.usecase.auth

import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import com.pdl.ticketdrop.usecase.auth.response.LoginUseCaseRes

interface LoginUseCase {
    fun execute(request: LoginUseCaseReq): LoginUseCaseRes
}
