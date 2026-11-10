package com.pdl.ticketdrop.usecase.auth.response

import com.pdl.ticketdrop.enums.UserRole
import java.time.Instant

data class LoginUseCaseRes(val accessToken: String, val expiresAt: Instant, val role: UserRole)
