package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto

interface VenueDao {
    fun findIdByName(name: String): Long?

    fun createWithSeats(map: VenueSeatingMapDto): Long
}
