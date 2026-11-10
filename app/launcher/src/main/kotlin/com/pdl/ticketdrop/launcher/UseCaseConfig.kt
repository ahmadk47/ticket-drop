package com.pdl.ticketdrop.launcher

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.EventPriceDao
import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dao.UserDao
import com.pdl.ticketdrop.port.PasswordVerifierPort
import com.pdl.ticketdrop.port.TokenIssuerPort
import com.pdl.ticketdrop.usecase.auth.LoginUseCase
import com.pdl.ticketdrop.usecase.auth.LoginUseCaseImpl
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCase
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCaseImpl
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import com.pdl.ticketdrop.usecase.event.GetEventUseCaseImpl
import com.pdl.ticketdrop.usecase.event.ListEventsUseCase
import com.pdl.ticketdrop.usecase.event.ListEventsUseCaseImpl
import com.pdl.ticketdrop.usecase.order.GetOrderUseCase
import com.pdl.ticketdrop.usecase.order.GetOrderUseCaseImpl
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCase
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCaseImpl
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.Duration

/** Use case implementations are framework-free; they are wired here. */
@Configuration
class UseCaseConfig {

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun listEventsUseCase(eventDao: EventDao): ListEventsUseCase = ListEventsUseCaseImpl(eventDao)

    @Bean
    fun getEventUseCase(eventDao: EventDao): GetEventUseCase = GetEventUseCaseImpl(eventDao)

    @Bean
    fun getEventSeatsUseCase(getEventUseCase: GetEventUseCase, eventSeatDao: EventSeatDao): GetEventSeatsUseCase =
        GetEventSeatsUseCaseImpl(getEventUseCase, eventSeatDao)

    @Bean
    fun getOrderUseCase(orderDao: OrderDao): GetOrderUseCase = GetOrderUseCaseImpl(orderDao)

    @Bean
    fun reserveSeatsUseCase(
        eventDao: EventDao,
        eventSeatDao: EventSeatDao,
        eventPriceDao: EventPriceDao,
        orderDao: OrderDao,
        clock: Clock,
        @Value("\${ticketdrop.hold-ttl:PT5M}") holdTtl: Duration,
    ): ReserveSeatsUseCase = ReserveSeatsUseCaseImpl(eventDao, eventSeatDao, eventPriceDao, orderDao, clock, holdTtl)

    @Bean
    fun loginUseCase(
        userDao: UserDao,
        passwordVerifier: PasswordVerifierPort,
        tokenIssuer: TokenIssuerPort,
    ): LoginUseCase = LoginUseCaseImpl(userDao, passwordVerifier, tokenIssuer)
}
