package com.pdl.ticketdrop.usecase.venue

import com.pdl.ticketdrop.usecase.venue.request.ImportVenueUseCaseReq
import com.pdl.ticketdrop.usecase.venue.response.ImportVenueUseCaseRes

interface ImportVenueUseCase {
    fun execute(request: ImportVenueUseCaseReq): ImportVenueUseCaseRes
}
