package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCase
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import com.pdl.ticketdrop.usecase.reservation.response.ReserveSeatsUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReservationServiceImpl(private val reserveSeatsUseCase: ReserveSeatsUseCase) : ReservationService {

    @Transactional
    override fun reserve(request: ReserveSeatsUseCaseReq): ReserveSeatsUseCaseRes {
        return reserveSeatsUseCase.execute(request)
    }
}
