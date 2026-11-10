package com.pdl.ticketdrop.paymentmock

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.runApplication

@SpringBootApplication
@EnableConfigurationProperties(MockProperties::class)
class PaymentMockApplication

fun main(args: Array<String>) {
    runApplication<PaymentMockApplication>(*args)
}
