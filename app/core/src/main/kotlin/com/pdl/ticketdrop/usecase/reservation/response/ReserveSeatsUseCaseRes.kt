package com.pdl.ticketdrop.usecase.reservation.response

import com.pdl.ticketdrop.dto.common.PriceDto
import java.time.Instant

data class ReserveSeatsUseCaseRes(
    val orderId: Long,
    val expiresAt: Instant,
    val total: PriceDto,
)
