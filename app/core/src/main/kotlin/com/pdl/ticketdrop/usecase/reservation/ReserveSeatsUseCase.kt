package com.pdl.ticketdrop.usecase.reservation

import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.reservation.response.ReserveSeatsUseCaseRes

interface ReserveSeatsUseCase {
    /**
     * Holds the requested seats and creates a PENDING_PAYMENT order.
     * Must run inside a transaction: on SeatUnavailableException the caller rolls back.
     */
    fun execute(request: ReserveSeatsUseCaseReq): ReserveSeatsUseCaseRes
}
