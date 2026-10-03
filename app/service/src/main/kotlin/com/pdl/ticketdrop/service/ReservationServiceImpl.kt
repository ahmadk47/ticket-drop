package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCase
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.reservation.response.ReserveSeatsUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReservationServiceImpl(private val reserveSeatsUseCase: ReserveSeatsUseCase) : ReservationService {

    /** Any failure (e.g. SeatUnavailableException) rolls back the order and partial holds. */
    @Transactional
    override fun reserve(request: ReserveSeatsUseCaseReq): ReserveSeatsUseCaseRes = reserveSeatsUseCase.execute(request)
}
