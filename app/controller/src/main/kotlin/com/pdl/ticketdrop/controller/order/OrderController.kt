package com.pdl.ticketdrop.controller.order

import com.pdl.ticketdrop.controller.order.response.OrderResponse
import com.pdl.ticketdrop.formatter.order.OrderResponseFormatter
import com.pdl.ticketdrop.service.OrderService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import java.security.Principal

@RestController
@RequestMapping("/orders")
class OrderController(
    private val orderService: OrderService,
    private val orderResponseFormatter: OrderResponseFormatter,
) {

    @GetMapping("/{orderId}")
    fun getOrder(@PathVariable orderId: Long, principal: Principal): OrderResponse =
        orderResponseFormatter.format(orderService.getOrder(orderId, principal.name))
}
