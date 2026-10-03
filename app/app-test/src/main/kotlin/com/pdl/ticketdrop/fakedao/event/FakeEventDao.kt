package com.pdl.ticketdrop.fakedao.event

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dto.event.EventDto

class FakeEventDao(vararg events: EventDto) : EventDao {
    private val events = events.associateBy { it.id }

    override fun findAll(): List<EventDto> = events.values.sortedBy { it.startsAt }
    override fun findById(id: Long): EventDto? = events[id]
}
