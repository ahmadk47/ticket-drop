package com.pdl.ticketdrop.fakeport.auth

import com.pdl.ticketdrop.port.PasswordVerifierPort

class FakePasswordVerifier : PasswordVerifierPort {
    override fun matches(rawPassword: String, passwordHash: String) = passwordHash == "hash:$rawPassword"
}
