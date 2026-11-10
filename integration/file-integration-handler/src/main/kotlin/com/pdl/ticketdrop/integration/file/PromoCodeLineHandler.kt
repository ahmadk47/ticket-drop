package com.pdl.ticketdrop.integration.file

import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.integration.common.message.PromoCodeLineMessage
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicies
import com.pdl.ticketdrop.service.PromoCodeService
import com.pdl.ticketdrop.usecase.promo.request.UpsertPromoCodeUseCaseReq
import org.springframework.stereotype.Component

@Component
class PromoCodeLineHandler(private val promoCodeService: PromoCodeService) : MessageHandler<PromoCodeLineMessage> {
    override val messageType = PromoCodeLineMessage::class
    override val pool = DispatcherPools.IMPORTS
    override val retryPolicy = RetryPolicies.transientDataErrors(maxAttempts = 2)

    override fun handle(message: PromoCodeLineMessage) {
        promoCodeService.upsert(parse(message))
    }

    private fun parse(message: PromoCodeLineMessage): UpsertPromoCodeUseCaseReq {
        val parts = message.line.split(",").map { it.trim() }
        if (parts.size != 4) throw ValidationException("line ${message.lineNumber}: expected eventId,code,discountPct,maxUses")
        fun number(value: String, name: String) =
            value.toLongOrNull() ?: throw ValidationException("line ${message.lineNumber}: $name '$value' is not a number")
        return UpsertPromoCodeUseCaseReq(
            eventId = number(parts[0], "eventId"),
            code = parts[1].uppercase(),
            discountPct = number(parts[2], "discountPct").toInt(),
            maxUses = number(parts[3], "maxUses").toInt(),
        )
    }
}
