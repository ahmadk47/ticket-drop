package com.pdl.ticketdrop.formatter.auth

import com.pdl.ticketdrop.controller.auth.response.LoginResponse
import com.pdl.ticketdrop.usecase.auth.response.LoginUseCaseRes
import org.springframework.stereotype.Component

@Component
class LoginResponseFormatter {
    fun format(res: LoginUseCaseRes) = LoginResponse(res.accessToken, res.expiresAt, res.role.name)
}
