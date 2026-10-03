package com.pdl.ticketdrop.dto.seat

import java.time.Instant

data class SeatHoldDto(val orderId: Long, val customerRef: String, val expiresAt: Instant)
