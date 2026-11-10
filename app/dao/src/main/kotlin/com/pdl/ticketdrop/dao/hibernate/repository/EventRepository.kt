package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_Event
import org.springframework.data.jpa.repository.JpaRepository

interface EventRepository : JpaRepository<TD_Event, Long>
