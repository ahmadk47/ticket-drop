package com.pdl.ticketdrop.usecase.auth

import com.pdl.ticketdrop.dao.UserDao
import com.pdl.ticketdrop.exception.InvalidCredentialsException
import com.pdl.ticketdrop.port.PasswordVerifierPort
import com.pdl.ticketdrop.port.TokenIssuerPort
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import com.pdl.ticketdrop.usecase.auth.response.LoginUseCaseRes
import com.pdl.ticketdrop.validation.Validator
import com.pdl.ticketdrop.validation.rules.CredentialsPresentRule

class LoginUseCaseImpl(
    private val userDao: UserDao,
    private val passwordVerifier: PasswordVerifierPort,
    private val tokenIssuer: TokenIssuerPort,
    private val validator: Validator<LoginUseCaseReq> = CredentialsPresentRule(),
) : LoginUseCase {

    override fun execute(request: LoginUseCaseReq): LoginUseCaseRes {
        validator.validate(request)
        val user = userDao.findByUsername(request.username)
            ?.takeIf { passwordVerifier.matches(request.password, it.passwordHash) }
            ?: throw InvalidCredentialsException()
        val token = tokenIssuer.issue(user)
        return LoginUseCaseRes(token.token, token.expiresAt, user.role)
    }
}
