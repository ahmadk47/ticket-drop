package com.pdl.ticketdrop.dao.hibernate.venue

import com.pdl.ticketdrop.dao.hibernate.HibernateDaoTest
import com.pdl.ticketdrop.dto.venue.SectionLayoutDto
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

class VenueHibernateDaoTest(
    @Autowired private val venueDao: VenueHibernateDao,
    @Autowired private val jdbc: JdbcTemplate,
) : HibernateDaoTest() {

    @Test
    fun `creates venue, sections and seats`() {
        val id = venueDao.createWithSeats(
            VenueSeatingMapDto("Riverside Hall", "Aqaba", listOf(SectionLayoutDto("Stalls", "STANDARD", 3, 4), SectionLayoutDto("Box", "VIP", 1, 2))),
        )

        assertThat(venueDao.findIdByName("Riverside Hall")).isEqualTo(id)
        val seats = jdbc.queryForObject(
            "select count(*) from TD_SEAT s join TD_VENUE_SECTION vs on vs.id = s.section_id where vs.venue_id = ?", Int::class.java, id,
        )
        assertThat(seats).isEqualTo(14)
        assertThat(jdbc.queryForObject("select max(row_label) from TD_SEAT s join TD_VENUE_SECTION vs on vs.id = s.section_id where vs.name = 'Stalls'", String::class.java)).isEqualTo("C")
    }
}
