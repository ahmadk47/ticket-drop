package com.pdl.ticketdrop.usecase.reservation

import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.reservation.response.ReserveSeatsUseCaseRes

interface ReserveSeatsUseCase {
    fun execute(request: ReserveSeatsUseCaseReq): ReserveSeatsUseCaseRes
}
