package com.pdl.ticketdrop.launcher.config

import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.port.PaymentPort
import com.pdl.ticketdrop.port.SeatEventPort
import com.pdl.ticketdrop.port.TicketExportPort
import com.pdl.ticketdrop.usecase.payment.ConfirmPurchaseUseCase
import com.pdl.ticketdrop.usecase.payment.ConfirmPurchaseUseCaseImpl
import com.pdl.ticketdrop.usecase.payment.FailPurchaseUseCase
import com.pdl.ticketdrop.usecase.payment.FailPurchaseUseCaseImpl
import com.pdl.ticketdrop.usecase.payment.PayOrderUseCase
import com.pdl.ticketdrop.usecase.payment.PayOrderUseCaseImpl
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock
import java.util.concurrent.Executor

@Configuration
class PaymentUseCaseConfig {

    @Bean
    fun payOrderUseCase(orderDao: OrderDao, paymentPort: PaymentPort): PayOrderUseCase = PayOrderUseCaseImpl(orderDao, paymentPort)

    /** Runs on a payments-pool thread and fans ticket generation out to the imports pool, so it never waits on its own pool. */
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
    fun failPurchaseUseCase(orderDao: OrderDao, eventSeatDao: EventSeatDao, seatEventPort: SeatEventPort, clock: Clock): FailPurchaseUseCase =
        FailPurchaseUseCaseImpl(orderDao, eventSeatDao, seatEventPort, clock)
}
