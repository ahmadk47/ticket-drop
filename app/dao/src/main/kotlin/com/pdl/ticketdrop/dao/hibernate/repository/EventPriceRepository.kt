package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.EventPriceEntity
import org.springframework.data.jpa.repository.JpaRepository

interface EventPriceRepository : JpaRepository<EventPriceEntity, Long> {
    fun findByEventId(eventId: Long): List<EventPriceEntity>
}
