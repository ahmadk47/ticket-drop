package com.pdl.ticketdrop.paymentmock

import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.math.BigDecimal

class PaymentControllerTest {

    private val publisher = mockk<PaymentResultPublisher>(relaxed = true)
    private val mockMvc = MockMvcBuilders.standaloneSetup(PaymentController(publisher)).build()

    @Test
    fun `accepts the payment and schedules the result`() {
        mockMvc.post("/payments") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"orderId":7,"amount":300.00,"currency":"JOD","customerRef":"customer1"}"""
        }.andExpect {
            status { isAccepted() }
            jsonPath("\$.paymentRef") { exists() }
        }

        verify { publisher.schedule(PaymentRequest(7, BigDecimal("300.00"), "JOD", "customer1"), any()) }
    }
}
