package com.pdl.ticketdrop.dao.hibernate.venue

import com.pdl.ticketdrop.dto.venue.SectionLayoutDto
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
import com.pdl.ticketdrop.entities.TD_Seat
import com.pdl.ticketdrop.entities.TD_Venue
import com.pdl.ticketdrop.entities.TD_VenueSection
import org.springframework.stereotype.Component

@Component
class VenueEntityMapper {

    fun toVenue(map: VenueSeatingMapDto) = TD_Venue(name = map.name, city = map.city)

    fun toSection(venueId: Long, layout: SectionLayoutDto) =
        TD_VenueSection(venueId = venueId, name = layout.name, priceTier = layout.priceTier)

    /** Rows A, B, C ... and seats 1..n per row. */
    fun toSeats(section: TD_VenueSection, layout: SectionLayoutDto): List<TD_Seat> =
        (0 until layout.rows).flatMap { row ->
            (1..layout.seatsPerRow).map { number -> TD_Seat(section = section, rowLabel = ('A' + row).toString(), seatNumber = number) }
        }
}
