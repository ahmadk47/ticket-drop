package com.pdl.ticketdrop.port

interface PasswordVerifierPort {
    fun matches(rawPassword: String, passwordHash: String): Boolean
}
