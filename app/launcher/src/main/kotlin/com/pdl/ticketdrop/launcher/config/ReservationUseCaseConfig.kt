package com.pdl.ticketdrop.launcher.config

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.EventPriceDao
import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.port.SeatEventPort
import com.pdl.ticketdrop.usecase.hold.ReleaseExpiredHoldsUseCase
import com.pdl.ticketdrop.usecase.hold.ReleaseExpiredHoldsUseCaseImpl
import com.pdl.ticketdrop.usecase.order.GetOrderUseCase
import com.pdl.ticketdrop.usecase.order.GetOrderUseCaseImpl
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCase
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCaseImpl
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.Duration

@Configuration
class ReservationUseCaseConfig {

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
    fun getOrderUseCase(orderDao: OrderDao): GetOrderUseCase = GetOrderUseCaseImpl(orderDao)

    @Bean
    fun releaseExpiredHoldsUseCase(
        orderDao: OrderDao,
        eventSeatDao: EventSeatDao,
        seatEventPort: SeatEventPort,
        clock: Clock,
    ): ReleaseExpiredHoldsUseCase = ReleaseExpiredHoldsUseCaseImpl(orderDao, eventSeatDao, seatEventPort, clock)
}
