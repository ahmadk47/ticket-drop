package com.pdl.ticketdrop.dao.hibernate.venue

import com.pdl.ticketdrop.dao.VenueDao
import com.pdl.ticketdrop.dao.hibernate.repository.SeatRepository
import com.pdl.ticketdrop.dao.hibernate.repository.VenueRepository
import com.pdl.ticketdrop.dao.hibernate.repository.VenueSectionRepository
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
import org.springframework.stereotype.Component

@Component
class VenueHibernateDao(
    private val venueRepository: VenueRepository,
    private val venueSectionRepository: VenueSectionRepository,
    private val seatRepository: SeatRepository,
    private val venueEntityMapper: VenueEntityMapper,
) : VenueDao {

    override fun findIdByName(name: String): Long? = venueRepository.findByName(name)?.id

    override fun createWithSeats(map: VenueSeatingMapDto): Long {
        val venueId = venueRepository.save(venueEntityMapper.toVenue(map)).id!!
        map.sections.forEach { layout ->
            val section = venueSectionRepository.save(venueEntityMapper.toSection(venueId, layout))
            seatRepository.saveAll(venueEntityMapper.toSeats(section, layout))
        }
        return venueId
    }
}
