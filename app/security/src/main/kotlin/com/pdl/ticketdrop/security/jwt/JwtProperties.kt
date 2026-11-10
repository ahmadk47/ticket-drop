package com.pdl.ticketdrop.security.jwt

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("ticketdrop.jwt")
data class JwtProperties(
    val keystorePath: String,
    val keystorePassword: String,
    val keyAlias: String = "jwt",
    val keyPassword: String,
    val issuer: String = "ticket-drop",
    val ttl: Duration = Duration.ofMinutes(30),
)
