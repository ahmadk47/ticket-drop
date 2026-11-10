package com.pdl.ticketdrop.security.jwt

import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.enums.UserRole
import com.pdl.ticketdrop.testsupport.TestKeyStores
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.time.Clock
import java.time.Duration

class JwtIssuerTest {

    @TempDir
    lateinit var dir: Path

    @Test
    fun `issues an rs256 token that the decoder accepts`() {
        val path = TestKeyStores.createJwtKeyStore(dir)
        val properties = JwtProperties(
            keystorePath = path.toString(),
            keystorePassword = TestKeyStores.STORE_PASSWORD,
            keyPassword = TestKeyStores.KEY_PASSWORD,
        )
        val config = JwtConfig()
        val keyPair = config.jwtKeyPair(properties)
        val issuer = JwtIssuer(config.jwtEncoder(keyPair), properties, Clock.systemUTC())

        val issued = issuer.issue(UserDto(1, "alice", "unused", UserRole.CUSTOMER))
        val jwt = config.jwtDecoder(keyPair, properties).decode(issued.token)

        assertThat(jwt.headers["alg"]).isEqualTo("RS256")
        assertThat(jwt.subject).isEqualTo("alice")
        assertThat(jwt.getClaimAsString(JwtIssuer.ROLE_CLAIM)).isEqualTo("CUSTOMER")
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("ticket-drop")
        assertThat(Duration.between(jwt.issuedAt, jwt.expiresAt)).isEqualTo(Duration.ofMinutes(30))
        assertThat(issued.expiresAt).isEqualTo(jwt.expiresAt)
    }
}
