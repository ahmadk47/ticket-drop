package com.pdl.ticketdrop.dao.hibernate.venue

import com.pdl.ticketdrop.dao.VenueDao
import com.pdl.ticketdrop.dao.hibernate.repository.SeatRepository
import com.pdl.ticketdrop.dao.hibernate.repository.VenueRepository
import com.pdl.ticketdrop.dao.hibernate.repository.VenueSectionRepository
import com.pdl.ticketdrop.dto.venue.SectionLayoutDto
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
import com.pdl.ticketdrop.entities.TD_Venue
import com.pdl.ticketdrop.entities.TD_VenueSection
import org.springframework.stereotype.Component

@Component
class VenueHibernateDao(
    private val venueRepository: VenueRepository,
    private val venueSectionRepository: VenueSectionRepository,
    private val seatRepository: SeatRepository,
    private val venueEntityMapper: VenueEntityMapper,
) : VenueDao {

    override fun findIdByName(name: String): Long? {
        val venue: TD_Venue? = venueRepository.findByName(name)
        if (venue == null) {
            return null
        }
        return venue.id
    }

    override fun createWithSeats(map: VenueSeatingMapDto): Long {
        val venue: TD_Venue = venueRepository.save(venueEntityMapper.toVenue(map))
        val venueId: Long = venue.id!!
        for (layout: SectionLayoutDto in map.sections) {
            val section: TD_VenueSection = venueSectionRepository.save(venueEntityMapper.toSection(venueId, layout))
            seatRepository.saveAll(venueEntityMapper.toSeats(section, layout))
        }
        return venueId
    }
}
