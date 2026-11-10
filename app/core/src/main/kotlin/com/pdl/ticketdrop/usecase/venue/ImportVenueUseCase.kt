package com.pdl.ticketdrop.usecase.venue

import com.pdl.ticketdrop.usecase.venue.request.ImportVenueUseCaseReq
import com.pdl.ticketdrop.usecase.venue.response.ImportVenueUseCaseRes

interface ImportVenueUseCase {
    /** Idempotent by venue name: a venue that already exists is left as it is. */
    fun execute(request: ImportVenueUseCaseReq): ImportVenueUseCaseRes
}
