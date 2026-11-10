package com.pdl.ticketdrop.controller.order

import com.pdl.ticketdrop.controller.standaloneMockMvc
import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.dto.order.OrderItemDto
import com.pdl.ticketdrop.enums.OrderStatus
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.formatter.order.OrderResponseFormatter
import com.pdl.ticketdrop.service.OrderService
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.springframework.test.web.servlet.get
import java.math.BigDecimal
import java.security.Principal
import java.time.Instant

class OrderControllerTest {

    private val orderService = mockk<OrderService>()
    private val mockMvc = standaloneMockMvc(OrderController(orderService, OrderResponseFormatter()))
    private val alice = Principal { "alice" }

    @Test
    fun `returns order with seat ids`() {
        every { orderService.getOrder(42, "alice") } returns OrderDto(
            id = 42,
            eventId = 1,
            customerRef = "alice",
            status = OrderStatus.PENDING_PAYMENT,
            total = PriceDto(BigDecimal("150.00"), "JOD"),
            items = listOf(OrderItemDto(7, BigDecimal("150.00"))),
            createdAt = Instant.parse("2026-11-01T10:00:00Z"),
        )

        mockMvc.get("/orders/42") { principal = alice }.andExpect {
            status { isOk() }
            jsonPath("$.id") { value(42) }
            jsonPath("$.status") { value("PENDING_PAYMENT") }
            jsonPath("$.seatIds[0]") { value(7) }
            jsonPath("$.currency") { value("JOD") }
        }
    }

    @Test
    fun `returns 404 for unknown order`() {
        every { orderService.getOrder(5, "alice") } throws NotFoundException("Order 5 not found")

        mockMvc.get("/orders/5") { principal = alice }.andExpect { status { isNotFound() } }
    }
}
