package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_Venue
import org.springframework.data.jpa.repository.JpaRepository

interface VenueRepository : JpaRepository<TD_Venue, Long> {
    fun findByName(name: String): TD_Venue?
}
