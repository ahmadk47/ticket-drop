package com.pdl.ticketdrop.fakeport.auth

import com.pdl.ticketdrop.dto.auth.IssuedTokenDto
import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.port.TokenIssuerPort
import java.time.Instant

class FakeTokenIssuer(private val expiresAt: Instant) : TokenIssuerPort {
    override fun issue(user: UserDto) = IssuedTokenDto("token-for-${user.username}", expiresAt)
}
