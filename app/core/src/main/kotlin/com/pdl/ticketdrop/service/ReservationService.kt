package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.reservation.response.ReserveSeatsUseCaseRes

interface ReservationService {
    fun reserve(request: ReserveSeatsUseCaseReq): ReserveSeatsUseCaseRes
}
