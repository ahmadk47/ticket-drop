package com.pdl.ticketdrop.integration.common.camel

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("ticketdrop.integration.retry")
data class TransportRetryProperties(
    val maximumRedeliveries: Int = 3,
    val redeliveryDelay: Duration = Duration.ofSeconds(1),
    val backoffMultiplier: Double = 2.0,
    val maximumRedeliveryDelay: Duration = Duration.ofSeconds(10),
)
