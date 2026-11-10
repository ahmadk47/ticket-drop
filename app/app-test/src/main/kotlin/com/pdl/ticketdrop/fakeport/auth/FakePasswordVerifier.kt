package com.pdl.ticketdrop.fakeport.auth

import com.pdl.ticketdrop.port.PasswordVerifierPort

/** Matches when the stored hash is "hash:" + the raw password. */
class FakePasswordVerifier : PasswordVerifierPort {
    override fun matches(rawPassword: String, passwordHash: String) = passwordHash == "hash:$rawPassword"
}
