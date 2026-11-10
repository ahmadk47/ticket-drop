package com.pdl.ticketdrop.security.password

import com.pdl.ticketdrop.port.PasswordVerifierPort
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.stereotype.Component

@Component
class BCryptPasswordVerifier : PasswordVerifierPort {
    private val encoder = BCryptPasswordEncoder()

    override fun matches(rawPassword: String, passwordHash: String): Boolean = encoder.matches(rawPassword, passwordHash)
}
