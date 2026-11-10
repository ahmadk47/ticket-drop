package com.pdl.ticketdrop.paymentmock

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.util.UUID

@RestController
class PaymentController(private val publisher: PaymentResultPublisher) {

    @PostMapping("/payments")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun pay(@RequestBody request: PaymentRequest): Map<String, String> {
        val paymentRef = "pay-" + UUID.randomUUID().toString().take(8)
        publisher.schedule(request, paymentRef)
        return mapOf("paymentRef" to paymentRef)
    }
}
