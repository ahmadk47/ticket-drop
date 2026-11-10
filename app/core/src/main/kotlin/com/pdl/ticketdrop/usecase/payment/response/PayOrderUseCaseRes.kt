package com.pdl.ticketdrop.usecase.payment.response

import com.pdl.ticketdrop.dto.common.PriceDto
import com.pdl.ticketdrop.enums.OrderStatus

data class PayOrderUseCaseRes(val orderId: Long, val status: OrderStatus, val charged: PriceDto)
