package com.pdl.ticketdrop.validation.rules

import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import com.pdl.ticketdrop.validation.Validator

class CredentialsPresentRule : Validator<LoginUseCaseReq> {
    override fun validate(target: LoginUseCaseReq) {
        if (target.username.isBlank() || target.password.isBlank()) {
            throw ValidationException("username and password are required")
        }
    }
}
