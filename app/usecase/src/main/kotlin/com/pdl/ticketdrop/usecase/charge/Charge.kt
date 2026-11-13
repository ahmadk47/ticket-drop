package com.pdl.ticketdrop.usecase.charge

import com.pdl.ticketdrop.dto.common.PriceDto
import java.math.BigDecimal

interface Charge {
    fun amount(): PriceDto
}

class OrderCharge(private val orderTotal: PriceDto) : Charge {
    override fun amount() = orderTotal
}

abstract class ChargeDecorator(protected val inner: Charge) : Charge

class ServiceFee(inner: Charge, private val feePerSeat: BigDecimal, private val seats: Int) : ChargeDecorator(inner) {
    override fun amount(): PriceDto {
        val base = inner.amount()
        return base.copy(amount = base.amount + feePerSeat.multiply(BigDecimal(seats)))
    }
}
