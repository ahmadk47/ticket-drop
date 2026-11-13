package com.pdl.ticketdrop.fakedao.event

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dto.event.EventDto

class FakeEventDao(vararg initialEvents: EventDto) : EventDao {
    private val events = HashMap<Long, EventDto>()

    init {
        for (event: EventDto in initialEvents) {
            events[event.id] = event
        }
    }

    override fun findAll(): List<EventDto> {
        val result = ArrayList<EventDto>(events.values)
        result.sortBy { event -> event.startsAt }
        return result
    }

    override fun findById(id: Long): EventDto? {
        return events[id]
    }
}
