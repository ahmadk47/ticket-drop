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

    @Bean(PAYMENT_SSL_CONTEXT)
    @ConditionalOnExpression("!'\${ticketdrop.payment.truststore-path:}'.isEmpty()")
    fun paymentSslContext(properties: PaymentProperties): SSLContextParameters {
        val truststore = KeyStoreParameters()
        truststore.resource = "file:${properties.truststorePath}"
        truststore.password = properties.truststorePassword
        truststore.type = "JKS"

        val trustManagers = TrustManagersParameters()
        trustManagers.keyStore = truststore

        val sslContext = SSLContextParameters()
        sslContext.trustManagers = trustManagers
        return sslContext
    }

    companion object {
        const val PAYMENT_SSL_CONTEXT = "paymentSslContext"
    }
}
