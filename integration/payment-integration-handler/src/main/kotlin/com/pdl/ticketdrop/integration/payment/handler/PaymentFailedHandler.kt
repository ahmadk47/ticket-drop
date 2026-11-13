package com.pdl.ticketdrop.integration.payment.handler

import com.pdl.ticketdrop.integration.common.message.PaymentFailedMessage
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicies
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicy
import com.pdl.ticketdrop.service.PurchaseService
import com.pdl.ticketdrop.usecase.payment.request.FailPurchaseUseCaseReq
import org.springframework.stereotype.Component
import kotlin.reflect.KClass

@Component
class PaymentFailedHandler(private val purchaseService: PurchaseService) : MessageHandler<PaymentFailedMessage> {
    override val messageType: KClass<PaymentFailedMessage> = PaymentFailedMessage::class
    override val pool: String = DispatcherPools.PAYMENTS
    override val retryPolicy: RetryPolicy = RetryPolicies.transientDataErrors()

    override fun handle(message: PaymentFailedMessage) {
        purchaseService.fail(FailPurchaseUseCaseReq(message.orderId, message.reason))
    }
}
