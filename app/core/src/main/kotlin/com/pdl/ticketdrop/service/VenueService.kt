package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.usecase.venue.request.ImportVenueUseCaseReq
import com.pdl.ticketdrop.usecase.venue.response.ImportVenueUseCaseRes

interface VenueService {
    fun importVenue(request: ImportVenueUseCaseReq): ImportVenueUseCaseRes
}
