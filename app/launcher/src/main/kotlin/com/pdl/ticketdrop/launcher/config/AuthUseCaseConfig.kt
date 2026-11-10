package com.pdl.ticketdrop.launcher.config

import com.pdl.ticketdrop.dao.UserDao
import com.pdl.ticketdrop.port.PasswordVerifierPort
import com.pdl.ticketdrop.port.TokenIssuerPort
import com.pdl.ticketdrop.usecase.auth.LoginUseCase
import com.pdl.ticketdrop.usecase.auth.LoginUseCaseImpl
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class AuthUseCaseConfig {

    @Bean
    fun loginUseCase(userDao: UserDao, passwordVerifier: PasswordVerifierPort, tokenIssuer: TokenIssuerPort): LoginUseCase =
        LoginUseCaseImpl(userDao, passwordVerifier, tokenIssuer)
}
