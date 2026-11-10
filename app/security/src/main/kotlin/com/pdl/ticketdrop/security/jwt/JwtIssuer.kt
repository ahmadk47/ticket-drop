package com.pdl.ticketdrop.security.jwt

import com.pdl.ticketdrop.dto.auth.IssuedTokenDto
import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.port.TokenIssuerPort
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.JwsHeader
import org.springframework.security.oauth2.jwt.JwtClaimsSet
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtEncoderParameters
import java.time.Clock
import java.time.temporal.ChronoUnit

class JwtIssuer(
    private val encoder: JwtEncoder,
    private val properties: JwtProperties,
    private val clock: Clock,
) : TokenIssuerPort {
    override fun issue(user: UserDto): IssuedTokenDto {
        val now = nowInWholeSecondsLikeJwtClaims()
        val expiresAt = now.plus(properties.ttl)
        val claims = JwtClaimsSet.builder()
            .issuer(properties.issuer)
            .subject(user.username)
            .issuedAt(now)
            .expiresAt(expiresAt)
            .claim(ROLE_CLAIM, user.role.name)
            .build()
        val header = JwsHeader.with(SignatureAlgorithm.RS256).build()
        val token = encoder.encode(JwtEncoderParameters.from(header, claims)).tokenValue
        return IssuedTokenDto(token, expiresAt)
    }

    private fun nowInWholeSecondsLikeJwtClaims() = clock.instant().truncatedTo(ChronoUnit.SECONDS)

    companion object {
        const val ROLE_CLAIM = "role"
    }
}
