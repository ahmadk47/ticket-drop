package com.pdl.ticketdrop.integration.payment.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("ticketdrop.payment")
data class PaymentProperties(
    val providerUrl: String,
    val resultsEndpoint: String = "jms:queue:payments.results",
    val consumers: Int = 10,
    /** Empty = no TLS trust configuration (plain HTTP, used in tests). */
    val truststorePath: String = "",
    val truststorePassword: String = "",
) {
    val tlsEnabled get() = truststorePath.isNotBlank()
}
