package com.pdl.ticketdrop.dao.hibernate.event

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.hibernate.repository.EventRepository
import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.entities.TD_Event
import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

@Component
class EventHibernateDao(
    private val eventRepository: EventRepository,
    private val eventEntityMapper: EventEntityMapper,
) : EventDao {

    override fun findAll(): List<EventDto> {
        return eventRepository.findAll(Sort.by("startsAt")).map(eventEntityMapper::toDto)
    }

    override fun findById(id: Long): EventDto? {
        val entity: TD_Event? = eventRepository.findByIdOrNull(id)
        if (entity == null) {
            return null
        }
        return eventEntityMapper.toDto(entity)
    }
}
