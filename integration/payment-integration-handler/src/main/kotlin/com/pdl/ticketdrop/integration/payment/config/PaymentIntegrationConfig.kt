package com.pdl.ticketdrop.integration.payment.config

import org.apache.camel.support.jsse.KeyStoreParameters
import org.apache.camel.support.jsse.SSLContextParameters
import org.apache.camel.support.jsse.TrustManagersParameters
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(PaymentProperties::class)
class PaymentIntegrationConfig {

    /** Trusts the payment provider's certificate from the truststore JKS; an untrusted cert fails the TLS handshake. */
    @Bean(PAYMENT_SSL_CONTEXT)
    @ConditionalOnExpression("!'\${ticketdrop.payment.truststore-path:}'.isEmpty()")
    fun paymentSslContext(properties: PaymentProperties) = SSLContextParameters().apply {
        trustManagers = TrustManagersParameters().apply {
            keyStore = KeyStoreParameters().apply {
                resource = "file:${properties.truststorePath}"
                password = properties.truststorePassword
                type = "JKS"
            }
        }
    }

    companion object {
        const val PAYMENT_SSL_CONTEXT = "paymentSslContext"
    }
}
