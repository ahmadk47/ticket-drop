package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_VenueSection
import org.springframework.data.jpa.repository.JpaRepository

interface VenueSectionRepository : JpaRepository<TD_VenueSection, Long>
