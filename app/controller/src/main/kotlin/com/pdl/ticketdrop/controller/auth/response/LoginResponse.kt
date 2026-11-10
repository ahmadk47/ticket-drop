package com.pdl.ticketdrop.controller.auth.response

import java.time.Instant

data class LoginResponse(val accessToken: String, val expiresAt: Instant, val role: String)
