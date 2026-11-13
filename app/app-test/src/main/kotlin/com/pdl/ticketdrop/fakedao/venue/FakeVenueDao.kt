package com.pdl.ticketdrop.fakedao.venue

import com.pdl.ticketdrop.dao.VenueDao
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto

class FakeVenueDao : VenueDao {
    val created = LinkedHashMap<Long, VenueSeatingMapDto>()
    private var nextId: Long = 1L

    override fun findIdByName(name: String): Long? {
        for ((id, map) in created) {
            if (map.name == name) {
                return id
            }
        }
        return null
    }

    override fun createWithSeats(map: VenueSeatingMapDto): Long {
        val id: Long = nextId
        nextId = nextId + 1
        created[id] = map
        return id
    }
}
