package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto

interface VenueDao {
    fun findIdByName(name: String): Long?

    /** Creates the venue, its sections and one seat per row/number. Returns the venue id. */
    fun createWithSeats(map: VenueSeatingMapDto): Long
}
