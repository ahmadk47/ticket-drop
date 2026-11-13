package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.venue.ImportVenueUseCase
import com.pdl.ticketdrop.usecase.venue.request.ImportVenueUseCaseReq
import com.pdl.ticketdrop.usecase.venue.response.ImportVenueUseCaseRes
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class VenueServiceImpl(private val importVenueUseCase: ImportVenueUseCase) : VenueService {

    @Transactional
    override fun importVenue(request: ImportVenueUseCaseReq): ImportVenueUseCaseRes {
        return importVenueUseCase.execute(request)
    }
}
