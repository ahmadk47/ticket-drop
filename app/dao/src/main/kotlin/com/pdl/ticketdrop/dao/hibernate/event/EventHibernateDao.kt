package com.pdl.ticketdrop.dao.hibernate.event

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.hibernate.repository.EventRepository
import com.pdl.ticketdrop.dto.event.EventDto
import org.springframework.data.domain.Sort
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Component

@Component
class EventHibernateDao(
    private val eventRepository: EventRepository,
    private val eventEntityMapper: EventEntityMapper,
) : EventDao {

    override fun findAll(): List<EventDto> =
        eventRepository.findAll(Sort.by("startsAt")).map(eventEntityMapper::toDto)

    override fun findById(id: Long): EventDto? =
        eventRepository.findByIdOrNull(id)?.let(eventEntityMapper::toDto)
}
