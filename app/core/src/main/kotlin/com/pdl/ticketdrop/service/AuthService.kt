package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import com.pdl.ticketdrop.usecase.auth.response.LoginUseCaseRes

interface AuthService {
    fun login(request: LoginUseCaseReq): LoginUseCaseRes
}
