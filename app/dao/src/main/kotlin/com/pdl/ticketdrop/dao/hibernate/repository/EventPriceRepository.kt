package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_EventPrice
import org.springframework.data.jpa.repository.JpaRepository

interface EventPriceRepository : JpaRepository<TD_EventPrice, Long> {
    fun findByEventId(eventId: Long): List<TD_EventPrice>
}
