package com.pdl.ticketdrop.validation.rules

import com.pdl.ticketdrop.dto.venue.SectionLayoutDto
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.usecase.venue.request.ImportVenueUseCaseReq
import com.pdl.ticketdrop.validation.Validator

class SeatingMapRule : Validator<ImportVenueUseCaseReq> {

    override fun validate(target: ImportVenueUseCaseReq) {
        val map: VenueSeatingMapDto = target.seatingMap
        if (map.name.isBlank() || map.city.isBlank()) {
            throw ValidationException("venue name and city are required")
        }
        if (map.sections.isEmpty()) {
            throw ValidationException("venue ${map.name} has no sections")
        }

        val sectionNames = HashSet<String>()
        for (section: SectionLayoutDto in map.sections) {
            if (!sectionNames.add(section.name)) {
                throw ValidationException("duplicate section names in ${map.name}")
            }
            if (section.rows < 1 || section.rows > MAX_ROWS) {
                throw ValidationException("section ${section.name}: rows must be 1-$MAX_ROWS")
            }
            if (section.seatsPerRow < 1 || section.seatsPerRow > MAX_SEATS_PER_ROW) {
                throw ValidationException("section ${section.name}: seatsPerRow must be 1-$MAX_SEATS_PER_ROW")
            }
            if (section.priceTier.isBlank()) {
                throw ValidationException("section ${section.name}: priceTier is required")
            }
        }
    }

    companion object {
        const val MAX_ROWS = 26
        const val MAX_SEATS_PER_ROW = 100
    }
}
