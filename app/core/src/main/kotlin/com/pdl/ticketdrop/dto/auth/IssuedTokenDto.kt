package com.pdl.ticketdrop.dto.auth

import java.time.Instant

data class IssuedTokenDto(val token: String, val expiresAt: Instant)
