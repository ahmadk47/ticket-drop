package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.EventEntity
import org.springframework.data.jpa.repository.JpaRepository

interface EventRepository : JpaRepository<EventEntity, Long>
