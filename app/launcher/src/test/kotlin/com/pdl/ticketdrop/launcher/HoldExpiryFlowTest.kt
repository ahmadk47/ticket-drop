package com.pdl.ticketdrop.launcher

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.jdbc.core.JdbcTemplate
import java.time.Duration

class HoldExpiryFlowTest(@Autowired private val jdbc: JdbcTemplate) : LauncherIntegrationTest() {

    @Test
    fun `the timer expires an unpaid order once its hold runs out and frees the seat`() {
        val token = login("customer1", CUSTOMER_PASSWORD)
        val res = rest.exchange("/events/1/reservations", HttpMethod.POST, withToken(token, mapOf("seatIds" to listOf(80))), Map::class.java)
        val orderId = (res.body!!["orderId"] as Number).toLong()

        jdbc.update("update TD_EVENT_SEAT set hold_expires_at = now() - interval '1 minute' where id = 80")

        await().atMost(Duration.ofSeconds(10)).untilAsserted {
            val order = rest.exchange("/orders/$orderId", HttpMethod.GET, withToken(token), Map::class.java).body!!
            assertThat(order["status"]).isEqualTo("EXPIRED")
            assertThat(jdbc.queryForObject("select status from TD_EVENT_SEAT where id = 80", String::class.java)).isEqualTo("FREE")
        }
    }
}
