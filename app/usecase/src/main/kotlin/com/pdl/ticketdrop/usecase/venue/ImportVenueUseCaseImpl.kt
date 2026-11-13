package com.pdl.ticketdrop.usecase.venue

import com.pdl.ticketdrop.dao.VenueDao
import com.pdl.ticketdrop.dto.venue.SectionLayoutDto
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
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
        val map: VenueSeatingMapDto = request.seatingMap

        var seatCount = 0
        for (section: SectionLayoutDto in map.sections) {
            seatCount += section.rows * section.seatsPerRow
        }

        val existingVenueId: Long? = venueDao.findIdByName(map.name)
        if (existingVenueId != null) {
            return ImportVenueUseCaseRes(existingVenueId, false, seatCount)
        }

        val newVenueId: Long = venueDao.createWithSeats(map)
        return ImportVenueUseCaseRes(newVenueId, true, seatCount)
    }
}
