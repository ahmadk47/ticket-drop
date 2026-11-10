package com.pdl.ticketdrop.integration.payment.handler

import com.pdl.ticketdrop.dto.payment.PaymentResultDto
import com.pdl.ticketdrop.enums.PaymentOutcome
import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import com.pdl.ticketdrop.integration.common.message.PaymentResultMessage
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.service.PurchaseService
import com.pdl.ticketdrop.usecase.payment.request.ConfirmPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import com.pdl.ticketdrop.usecase.payment.response.ConfirmPurchaseUseCaseRes
import com.pdl.ticketdrop.usecase.payment.response.FailPurchaseUseCaseRes
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test

class PaymentHandlersTest {

    private val purchaseService = mockk<PurchaseService> {
        every { confirm(any()) } returns ConfirmPurchaseUseCaseRes(true, 2)
        every { fail(any()) } returns FailPurchaseUseCaseRes(true)
    }

    @Test
    fun `paid result confirms the purchase`() {
        PaymentResultHandler(purchaseService).handle(PaymentResultMessage(PaymentResultDto(5, PaymentOutcome.PAID, "pay-9")))

        verify { purchaseService.confirm(ConfirmPurchaseUseCaseReq(5, "pay-9")) }
    }

    @Test
    fun `declined result fails the purchase`() {
        PaymentResultHandler(purchaseService).handle(PaymentResultMessage(PaymentResultDto(5, PaymentOutcome.FAILED, null)))

        verify { purchaseService.fail(FailPurchaseUseCaseReq(5, "payment declined")) }
    }

    @Test
    fun `unreachable provider fails the purchase and both handlers use the payments pool`() {
        val handler = PaymentFailedHandler(purchaseService)
        handler.handle(PaymentFailedMessage(6, "provider down"))

        verify { purchaseService.fail(FailPurchaseUseCaseReq(6, "provider down")) }
        assertThat(handler.pool).isEqualTo(DispatcherPools.PAYMENTS)
        assertThat(PaymentResultHandler(purchaseService).pool).isEqualTo(DispatcherPools.PAYMENTS)
    }
}
