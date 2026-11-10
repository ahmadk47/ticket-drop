package com.pdl.ticketdrop.launcher

import com.pdl.ticketdrop.enums.SeatStatus
import com.pdl.ticketdrop.exception.SeatUnavailableException
import com.pdl.ticketdrop.service.EventService
import com.pdl.ticketdrop.service.ReservationService
import com.pdl.ticketdrop.usecase.reservation.request.ReserveSeatsUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.web.client.TestRestTemplate
import org.springframework.context.annotation.Import
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import java.util.concurrent.Callable
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors

@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = [
        "spring.liquibase.enabled=true",
        "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml",
        "spring.liquibase.contexts=dev",
    ],
)
@Import(PostgresTestConfig::class)
class ReservationFlowTest(
    @Autowired private val rest: TestRestTemplate,
    @Autowired private val reservationService: ReservationService,
    @Autowired private val eventService: EventService,
    @Autowired private val jdbc: JdbcTemplate,
) {

    @Test
    fun `reserve then read the pending order over http`() {
        val reserve = rest.postForEntity(
            "/events/1/reservations",
            mapOf("seatIds" to listOf(10, 11), "customerRef" to "alice"),
            Map::class.java,
        )
        assertThat(reserve.statusCode).isEqualTo(HttpStatus.CREATED)
        val orderId = (reserve.body!!["orderId"] as Number).toLong()

        val order = rest.getForEntity("/orders/$orderId", Map::class.java)
        assertThat(order.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(order.body!!["status"]).isEqualTo("PENDING_PAYMENT")
        assertThat((order.body!!["totalAmount"] as Number).toDouble()).isEqualTo(300.0)

        val seats = eventService.getSeats(1).associateBy { it.id }
        assertThat(seats.getValue(10).status).isEqualTo(SeatStatus.HELD)
    }

    @Test
    fun `reserving a taken seat returns 409 and leaves no orphan order`() {
        rest.postForEntity("/events/1/reservations", mapOf("seatIds" to listOf(20), "customerRef" to "alice"), Map::class.java)
        val ordersBefore = jdbc.queryForObject("select count(*) from customer_order", Long::class.java)

        val conflict = rest.postForEntity(
            "/events/1/reservations",
            mapOf("seatIds" to listOf(21, 20), "customerRef" to "bob"),
            Map::class.java,
        )

        assertThat(conflict.statusCode).isEqualTo(HttpStatus.CONFLICT)
        assertThat(conflict.body!!["seatIds"]).isEqualTo(listOf(20))
        assertThat(jdbc.queryForObject("select count(*) from customer_order", Long::class.java)).isEqualTo(ordersBefore)
        assertThat(jdbc.queryForObject("select status from event_seat where id = 21", String::class.java)).isEqualTo("FREE")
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
            jdbc.queryForObject("select count(*) from order_item where event_seat_id = ?", Long::class.java, seatId),
        ).isEqualTo(1)
    }

    @Test
    fun `lists seeded event and its seats over http`() {
        val events = rest.getForEntity("/events", List::class.java)
        assertThat(events.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(events.body).isNotEmpty

        val seats = rest.getForEntity("/events/1/seats", List::class.java)
        assertThat(seats.body).hasSize(400)

        assertThat(rest.getForEntity("/events/999", Map::class.java).statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }
}
