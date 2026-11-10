package com.pdl.ticketdrop.usecase.venue

import com.pdl.ticketdrop.dao.VenueDao
import com.pdl.ticketdrop.usecase.venue.request.ImportVenueUseCaseReq
import com.pdl.ticketdrop.usecase.venue.response.ImportVenueUseCaseRes
import com.pdl.ticketdrop.validation.Validator
import com.pdl.ticketdrop.validation.rules.SeatingMapRule

class ImportVenueUseCaseImpl(
    private val venueDao: VenueDao,
    private val validator: Validator<ImportVenueUseCaseReq> = SeatingMapRule(),
) : ImportVenueUseCase {

    override fun execute(request: ImportVenueUseCaseReq): ImportVenueUseCaseRes {
        validator.validate(request)
        val map = request.seatingMap
        val seatCount = map.sections.sumOf { it.rows * it.seatsPerRow }
        venueDao.findIdByName(map.name)?.let { return ImportVenueUseCaseRes(it, created = false, seatCount = seatCount) }
        return ImportVenueUseCaseRes(venueDao.createWithSeats(map), created = true, seatCount = seatCount)
    }
}
