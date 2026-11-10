package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_Seat
import org.springframework.data.jpa.repository.JpaRepository

interface SeatRepository : JpaRepository<TD_Seat, Long>
