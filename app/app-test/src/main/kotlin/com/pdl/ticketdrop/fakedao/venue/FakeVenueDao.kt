package com.pdl.ticketdrop.fakedao.venue

import com.pdl.ticketdrop.dao.VenueDao
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto

class FakeVenueDao : VenueDao {
    val created = linkedMapOf<Long, VenueSeatingMapDto>()
    private var nextId = 1L

    override fun findIdByName(name: String): Long? = created.entries.firstOrNull { it.value.name == name }?.key

    override fun createWithSeats(map: VenueSeatingMapDto): Long = nextId++.also { created[it] = map }
}
