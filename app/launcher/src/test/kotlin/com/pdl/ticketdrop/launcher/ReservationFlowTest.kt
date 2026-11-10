package com.pdl.ticketdrop.launcher

import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.exception.SeatUnavailableException
import com.pdl.ticketdrop.service.EventService
import com.pdl.ticketdrop.service.ReservationService
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

class ReservationFlowTest(
    @Autowired private val reservationService: ReservationService,
    @Autowired private val eventService: EventService,
    @Autowired private val jdbc: JdbcTemplate,
) : LauncherIntegrationTest() {

    private fun reserve(token: String, vararg seatIds: Long) = rest.exchange(
        "/events/1/reservations", HttpMethod.POST, withToken(token, mapOf("seatIds" to seatIds.toList())), Map::class.java,
    )

    @Test
    fun `logged-in customer reserves and reads the pending order`() {
        val token = login("customer1", CUSTOMER_PASSWORD)

        val reserve = reserve(token, 10, 11)
        assertThat(reserve.statusCode).isEqualTo(HttpStatus.CREATED)
        val orderId = (reserve.body!!["orderId"] as Number).toLong()

        val order = rest.exchange("/orders/$orderId", HttpMethod.GET, withToken(token), Map::class.java)
        assertThat(order.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(order.body!!["status"]).isEqualTo("PENDING_PAYMENT")
        assertThat(order.body!!["customerRef"]).isEqualTo("customer1")
        assertThat((order.body!!["totalAmount"] as Number).toDouble()).isEqualTo(300.0)
        assertThat(eventService.getSeats(1).single { it.id == 10L }.status).isEqualTo(SeatStatus.HELD)
    }

    @Test
    fun `another customer cannot read the order`() {
        val orderId = (reserve(login("customer1", CUSTOMER_PASSWORD), 40).body!!["orderId"] as Number).toLong()

        val other = rest.exchange("/orders/$orderId", HttpMethod.GET, withToken(login("customer2", CUSTOMER_PASSWORD)), Map::class.java)

        assertThat(other.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }

    @Test
    fun `reserving a taken seat returns 409 and leaves no orphan order`() {
        reserve(login("customer1", CUSTOMER_PASSWORD), 20)
        val ordersBefore = jdbc.queryForObject("select count(*) from TD_CUSTOMER_ORDER", Long::class.java)

        val conflict = reserve(login("customer2", CUSTOMER_PASSWORD), 21, 20)

        assertThat(conflict.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(conflict.body!!["seatIds"]).isEqualTo(listOf(20))
        assertThat(jdbc.queryForObject("select count(*) from TD_CUSTOMER_ORDER", Long::class.java)).isEqualTo(ordersBefore)
        assertThat(jdbc.queryForObject("select status from TD_EVENT_SEAT where id = 21", String::class.java)).isEqualTo("FREE")
    }

    @Test
    fun `only one of 50 concurrent reservations for the same seat wins`() {
        val seatId = 30L
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(50)
        val results = (1..50).map { n ->
            pool.submit(Callable {
                start.await()
                try {
                    reservationService.reserve(ReserveSeatsUseCaseReq(1, listOf(seatId), "user-$n"))
                    true
                } catch (e: SeatUnavailableException) {
                    false
                }
            })
        }
        start.countDown()
        val wins = results.count { it.get() }
        pool.shutdown()

        assertThat(wins).isEqualTo(1)
        assertThat(
            jdbc.queryForObject("select count(*) from TD_ORDER_ITEM where event_seat_id = ?", Long::class.java, seatId),
        ).isEqualTo(1)
    }

    @Test
    fun `event browsing is public`() {
        assertThat(rest.getForEntity("/events", List::class.java).statusCode).isEqualTo(HttpStatus.OK)
        assertThat(rest.getForEntity("/events/1/seats", List::class.java).body).hasSize(400)
        assertThat(rest.getForEntity("/events/999", Map::class.java).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }
}
