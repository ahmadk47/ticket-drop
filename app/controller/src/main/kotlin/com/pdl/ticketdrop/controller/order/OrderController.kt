package com.pdl.ticketdrop.controller.order

import com.pdl.ticketdrop.controller.order.response.OrderResponse
import com.pdl.ticketdrop.controller.order.response.PaymentAcceptedResponse
import com.pdl.ticketdrop.formatter.order.OrderResponseFormatter
import com.pdl.ticketdrop.formatter.order.PaymentAcceptedResponseFormatter
import com.pdl.ticketdrop.service.OrderService
import com.pdl.ticketdrop.service.PaymentService
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/orders")
class OrderController(
    private val orderService: OrderService,
    private val paymentService: PaymentService,
    private val orderResponseFormatter: OrderResponseFormatter,
    private val paymentAcceptedResponseFormatter: PaymentAcceptedResponseFormatter,
) {

    @GetMapping("/{orderId}")
    fun getOrder(@PathVariable orderId: Long): OrderResponse {
        return orderResponseFormatter.format(orderService.getOrder(orderId))
    }

    @PostMapping("/{orderId}/payment")
    @ResponseStatus(HttpStatus.ACCEPTED)
    fun payOrder(@PathVariable orderId: Long): PaymentAcceptedResponse {
        return paymentAcceptedResponseFormatter.format(paymentService.pay(orderId))
    }
}
