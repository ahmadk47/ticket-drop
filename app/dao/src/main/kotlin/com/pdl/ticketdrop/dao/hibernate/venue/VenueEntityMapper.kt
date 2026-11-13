package com.pdl.ticketdrop.dao.hibernate.venue

import com.pdl.ticketdrop.dto.venue.SectionLayoutDto
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
import com.pdl.ticketdrop.entities.TD_Seat
import com.pdl.ticketdrop.entities.TD_Venue
import com.pdl.ticketdrop.entities.TD_VenueSection
import org.springframework.stereotype.Component

@Component
class VenueEntityMapper {

    fun toVenue(map: VenueSeatingMapDto): TD_Venue {
        return TD_Venue(name = map.name, city = map.city)
    }

    fun toSection(venueId: Long, layout: SectionLayoutDto): TD_VenueSection {
        return TD_VenueSection(venueId = venueId, name = layout.name, priceTier = layout.priceTier)
    }

    fun toSeats(section: TD_VenueSection, layout: SectionLayoutDto): List<TD_Seat> {
        val seats = ArrayList<TD_Seat>()
        for (row in 0 until layout.rows) {
            val rowLabel: String = ('A' + row).toString()
            for (number in 1..layout.seatsPerRow) {
                seats.add(TD_Seat(section = section, rowLabel = rowLabel, seatNumber = number))
            }
        }
        return seats
    }
}
