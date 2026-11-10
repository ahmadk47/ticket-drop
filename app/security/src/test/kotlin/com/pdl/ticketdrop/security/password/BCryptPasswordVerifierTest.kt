package com.pdl.ticketdrop.security.password

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class BCryptPasswordVerifierTest {

    private val verifier = BCryptPasswordVerifier()

    @Test
    fun `matches the dev seed hash and rejects a wrong password`() {
        val customerHash = "\$2a\$10\$cKvdeigDsdGGeQoHyz/fbOdHLwPLKrldEO4vi6Y/6Y06gf/9WMwhC"

        assertThat(verifier.matches("customer-pass", customerHash)).isTrue()
        assertThat(verifier.matches("wrong", customerHash)).isFalse()
    }
}
