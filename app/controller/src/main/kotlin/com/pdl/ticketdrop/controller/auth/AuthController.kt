package com.pdl.ticketdrop.controller.auth

import com.pdl.ticketdrop.controller.auth.request.LoginRequest
import com.pdl.ticketdrop.controller.auth.response.LoginResponse
import com.pdl.ticketdrop.formatter.auth.LoginRequestFormatter
import com.pdl.ticketdrop.formatter.auth.LoginResponseFormatter
import com.pdl.ticketdrop.service.AuthService
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/auth")
class AuthController(
    private val authService: AuthService,
    private val loginRequestFormatter: LoginRequestFormatter,
    private val loginResponseFormatter: LoginResponseFormatter,
) {

    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): LoginResponse =
        loginResponseFormatter.format(authService.login(loginRequestFormatter.format(request)))
}
