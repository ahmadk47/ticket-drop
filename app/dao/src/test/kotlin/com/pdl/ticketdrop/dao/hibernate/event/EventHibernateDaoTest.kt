package com.pdl.ticketdrop.dao.hibernate.event

import com.pdl.ticketdrop.dao.hibernate.HibernateDaoTest
import com.pdl.ticketdrop.enums.EventStatus
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

class EventHibernateDaoTest(@Autowired private val eventDao: EventHibernateDao) : HibernateDaoTest() {

    @Test
    fun `reads seeded event`() {
        val event = eventDao.findById(1)!!

        assertThat(event.name).isEqualTo("Launch Night")
        assertThat(event.status).isEqualTo(EventStatus.ON_SALE)
        assertThat(eventDao.findAll().map { it.id }).contains(1L)
        assertThat(eventDao.findById(999)).isNull()
    }
}
