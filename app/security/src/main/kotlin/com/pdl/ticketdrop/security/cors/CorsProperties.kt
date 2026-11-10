package com.pdl.ticketdrop.security.cors

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("ticketdrop.cors")
data class CorsProperties(
    val allowedOrigins: List<String> = listOf("http://localhost:4200"),
    val maxAge: Duration = Duration.ofHours(1),
)
