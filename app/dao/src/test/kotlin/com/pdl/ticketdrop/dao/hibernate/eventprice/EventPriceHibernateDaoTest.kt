package com.pdl.ticketdrop.dao.hibernate.eventprice

import com.pdl.ticketdrop.dao.hibernate.HibernateDaoTest
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired

class EventPriceHibernateDaoTest(@Autowired private val priceDao: EventPriceHibernateDao) : HibernateDaoTest() {

    @Test
    fun `reads prices by tier`() {
        val prices = priceDao.findByEvent(1)

        assertThat(prices.getValue("VIP").amount).isEqualByComparingTo("150.00")
        assertThat(prices.getValue("STANDARD").currency).isEqualTo("JOD")
    }
}
