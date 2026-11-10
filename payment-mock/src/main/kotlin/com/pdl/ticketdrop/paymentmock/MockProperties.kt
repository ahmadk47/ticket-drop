package com.pdl.ticketdrop.paymentmock

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("payment-mock")
data class MockProperties(
    val minDelay: Duration = Duration.ofSeconds(1),
    val maxDelay: Duration = Duration.ofSeconds(3),
    val declineCustomers: List<String> = listOf("customer2"),
    val resultsQueue: String = "payments.results",
)
