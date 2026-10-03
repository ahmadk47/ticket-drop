package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.event.EventDto

interface EventDao {
    fun findAll(): List<EventDto>
    fun findById(id: Long): EventDto?
}
