package com.pdl.ticketdrop.dao.hibernate

import com.pdl.ticketdrop.dao.hibernate.event.EventEntityMapper
import com.pdl.ticketdrop.dao.hibernate.event.EventHibernateDao
import com.pdl.ticketdrop.dao.hibernate.integration.IntegrationLogEntityMapper
import com.pdl.ticketdrop.dao.hibernate.integration.IntegrationLogHibernateDao
import com.pdl.ticketdrop.dao.hibernate.eventprice.EventPriceEntityMapper
import com.pdl.ticketdrop.dao.hibernate.eventprice.EventPriceHibernateDao
import com.pdl.ticketdrop.dao.hibernate.order.OrderEntityMapper
import com.pdl.ticketdrop.dao.hibernate.promo.PromoCodeEntityMapper
import com.pdl.ticketdrop.dao.hibernate.venue.VenueEntityMapper
import com.pdl.ticketdrop.dao.hibernate.venue.VenueHibernateDao
import com.pdl.ticketdrop.dao.hibernate.promo.PromoCodeHibernateDao
import com.pdl.ticketdrop.dao.hibernate.order.OrderHibernateDao
import com.pdl.ticketdrop.dao.hibernate.seat.EventSeatEntityMapper
import com.pdl.ticketdrop.dao.hibernate.seat.EventSeatHibernateDao
import com.pdl.ticketdrop.dao.hibernate.user.UserEntityMapper
import com.pdl.ticketdrop.dao.hibernate.user.UserHibernateDao
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import

/** Shared setup so every DAO test reuses one Spring context and one Postgres container. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(
    PostgresTestConfig::class,
    EventHibernateDao::class, EventEntityMapper::class,
    EventSeatHibernateDao::class, EventSeatEntityMapper::class,
    EventPriceHibernateDao::class, EventPriceEntityMapper::class,
    OrderHibernateDao::class, OrderEntityMapper::class,
    UserHibernateDao::class, UserEntityMapper::class,
    IntegrationLogHibernateDao::class, IntegrationLogEntityMapper::class,
    PromoCodeHibernateDao::class, PromoCodeEntityMapper::class,
    VenueHibernateDao::class, VenueEntityMapper::class,
)
abstract class HibernateDaoTest
