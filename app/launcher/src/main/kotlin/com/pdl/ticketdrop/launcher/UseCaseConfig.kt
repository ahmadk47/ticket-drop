package com.pdl.ticketdrop.launcher

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.dao.EventPriceDao
import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dao.PromoCodeDao
import com.pdl.ticketdrop.dao.UserDao
import com.pdl.ticketdrop.dao.VenueDao
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.port.AttendanceExportPort
import com.pdl.ticketdrop.port.PasswordVerifierPort
import com.pdl.ticketdrop.port.PaymentPort
import com.pdl.ticketdrop.port.SeatEventPort
import com.pdl.ticketdrop.port.TicketExportPort
import com.pdl.ticketdrop.usecase.payment.ConfirmPurchaseUseCase
import com.pdl.ticketdrop.usecase.payment.ConfirmPurchaseUseCaseImpl
import com.pdl.ticketdrop.usecase.payment.FailPurchaseUseCase
import com.pdl.ticketdrop.usecase.payment.FailPurchaseUseCaseImpl
import com.pdl.ticketdrop.usecase.payment.PayOrderUseCase
import com.pdl.ticketdrop.usecase.payment.PayOrderUseCaseImpl
import com.pdl.ticketdrop.port.TokenIssuerPort
import com.pdl.ticketdrop.usecase.admin.ExportAttendanceUseCase
import com.pdl.ticketdrop.usecase.admin.ExportAttendanceUseCaseImpl
import com.pdl.ticketdrop.usecase.admin.GetEventStatsUseCase
import com.pdl.ticketdrop.usecase.admin.GetEventStatsUseCaseImpl
import com.pdl.ticketdrop.usecase.admin.ListIntegrationLogUseCase
import com.pdl.ticketdrop.usecase.admin.ListIntegrationLogUseCaseImpl
import com.pdl.ticketdrop.usecase.auth.LoginUseCase
import com.pdl.ticketdrop.usecase.auth.LoginUseCaseImpl
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCase
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCaseImpl
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import com.pdl.ticketdrop.usecase.event.GetEventUseCaseImpl
import com.pdl.ticketdrop.usecase.event.ListEventsUseCase
import com.pdl.ticketdrop.usecase.event.ListEventsUseCaseImpl
import com.pdl.ticketdrop.usecase.hold.ReleaseExpiredHoldsUseCase
import com.pdl.ticketdrop.usecase.hold.ReleaseExpiredHoldsUseCaseImpl
import com.pdl.ticketdrop.usecase.order.GetOrderUseCase
import com.pdl.ticketdrop.usecase.promo.UpsertPromoCodeUseCase
import com.pdl.ticketdrop.usecase.promo.UpsertPromoCodeUseCaseImpl
import com.pdl.ticketdrop.usecase.order.GetOrderUseCaseImpl
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCase
import com.pdl.ticketdrop.usecase.venue.ImportVenueUseCase
import com.pdl.ticketdrop.usecase.venue.ImportVenueUseCaseImpl
import com.pdl.ticketdrop.usecase.reservation.ReserveSeatsUseCaseImpl
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.time.Duration
import java.util.concurrent.Executor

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

    @Bean
    fun payOrderUseCase(orderDao: OrderDao, paymentPort: PaymentPort): PayOrderUseCase =
        PayOrderUseCaseImpl(orderDao, paymentPort)

    /** Runs on a payments-pool thread; ticket generation fans out to the imports pool, so it never waits on its own pool. */
    @Bean
    fun confirmPurchaseUseCase(
        orderDao: OrderDao,
        eventSeatDao: EventSeatDao,
        seatEventPort: SeatEventPort,
        ticketExportPort: TicketExportPort,
        @Qualifier(DispatcherPools.IMPORTS_BEAN) ticketExecutor: Executor,
        clock: Clock,
    ): ConfirmPurchaseUseCase =
        ConfirmPurchaseUseCaseImpl(orderDao, eventSeatDao, seatEventPort, ticketExportPort, ticketExecutor, clock)

    @Bean
    fun failPurchaseUseCase(
        orderDao: OrderDao,
        eventSeatDao: EventSeatDao,
        seatEventPort: SeatEventPort,
        clock: Clock,
    ): FailPurchaseUseCase = FailPurchaseUseCaseImpl(orderDao, eventSeatDao, seatEventPort, clock)

    @Bean
    fun releaseExpiredHoldsUseCase(
        orderDao: OrderDao,
        eventSeatDao: EventSeatDao,
        seatEventPort: SeatEventPort,
        clock: Clock,
    ): ReleaseExpiredHoldsUseCase = ReleaseExpiredHoldsUseCaseImpl(orderDao, eventSeatDao, seatEventPort, clock)

    @Bean
    fun upsertPromoCodeUseCase(eventDao: EventDao, promoCodeDao: PromoCodeDao): UpsertPromoCodeUseCase =
        UpsertPromoCodeUseCaseImpl(eventDao, promoCodeDao)

    @Bean
    fun importVenueUseCase(venueDao: VenueDao): ImportVenueUseCase = ImportVenueUseCaseImpl(venueDao)

    @Bean
    fun getEventStatsUseCase(getEventUseCase: GetEventUseCase, eventSeatDao: EventSeatDao): GetEventStatsUseCase =
        GetEventStatsUseCaseImpl(getEventUseCase, eventSeatDao)

    @Bean
    fun listIntegrationLogUseCase(integrationLogDao: IntegrationLogDao): ListIntegrationLogUseCase =
        ListIntegrationLogUseCaseImpl(integrationLogDao)

    @Bean
    fun exportAttendanceUseCase(
        getEventUseCase: GetEventUseCase,
        eventSeatDao: EventSeatDao,
        attendanceExportPort: AttendanceExportPort,
    ): ExportAttendanceUseCase = ExportAttendanceUseCaseImpl(getEventUseCase, eventSeatDao, attendanceExportPort)
}
