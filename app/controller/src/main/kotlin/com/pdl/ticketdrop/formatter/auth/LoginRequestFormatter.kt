package com.pdl.ticketdrop.formatter.auth

import com.pdl.ticketdrop.controller.auth.request.LoginRequest
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import org.springframework.stereotype.Component

@Component
class LoginRequestFormatter {
    fun format(request: LoginRequest) = LoginUseCaseReq(request.username, request.password)
}
