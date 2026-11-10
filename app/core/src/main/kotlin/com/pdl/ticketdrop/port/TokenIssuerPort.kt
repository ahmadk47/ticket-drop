package com.pdl.ticketdrop.port

import com.pdl.ticketdrop.dto.auth.IssuedTokenDto
import com.pdl.ticketdrop.dto.user.UserDto

interface TokenIssuerPort {
    fun issue(user: UserDto): IssuedTokenDto
}
