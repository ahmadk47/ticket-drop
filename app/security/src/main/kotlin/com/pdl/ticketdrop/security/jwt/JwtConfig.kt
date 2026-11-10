package com.pdl.ticketdrop.security.jwt

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.proc.SecurityContext
import com.pdl.ticketdrop.port.TokenIssuerPort
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import java.security.KeyPair
import java.security.interfaces.RSAPublicKey
import java.time.Clock

@Configuration
@EnableConfigurationProperties(JwtProperties::class)
class JwtConfig {

    @Bean
    fun jwtKeyPair(properties: JwtProperties): KeyPair = KeyStoreLoader.loadRsaKeyPair(
        properties.keystorePath, properties.keystorePassword, properties.keyAlias, properties.keyPassword,
    )

    @Bean
    fun jwtEncoder(jwtKeyPair: KeyPair): JwtEncoder {
        val rsaKey = RSAKey.Builder(jwtKeyPair.public as RSAPublicKey).privateKey(jwtKeyPair.private).build()
        return NimbusJwtEncoder(ImmutableJWKSet<SecurityContext>(JWKSet(rsaKey)))
    }

    @Bean
    fun jwtDecoder(jwtKeyPair: KeyPair, properties: JwtProperties): JwtDecoder =
        NimbusJwtDecoder.withPublicKey(jwtKeyPair.public as RSAPublicKey).build().apply {
            setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer))
        }

    @Bean
    fun tokenIssuer(jwtEncoder: JwtEncoder, properties: JwtProperties, clock: Clock): TokenIssuerPort =
        JwtIssuer(jwtEncoder, properties, clock)
}
