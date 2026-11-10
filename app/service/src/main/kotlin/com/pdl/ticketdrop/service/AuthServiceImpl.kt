package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.auth.LoginUseCase
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import com.pdl.ticketdrop.usecase.auth.response.LoginUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AuthServiceImpl(private val loginUseCase: LoginUseCase) : AuthService {

    @Transactional(readOnly = true)
    override fun login(request: LoginUseCaseReq): LoginUseCaseRes = loginUseCase.execute(request)
}
