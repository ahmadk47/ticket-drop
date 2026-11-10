package com.pdl.ticketdrop.launcher

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.Awaitility.await
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.jms.core.JmsTemplate
import java.nio.file.Files
import java.time.Duration

class PaymentFlowTest(
    @Autowired private val jms: JmsTemplate,
    @Autowired private val jdbc: JdbcTemplate,
) : LauncherIntegrationTest() {

    private fun reserve(token: String, vararg seatIds: Long): Long {
        val res = rest.exchange(
            "/events/1/reservations", HttpMethod.POST, withToken(token, mapOf("seatIds" to seatIds.toList())), Map::class.java,
        )
        return (res.body!!["orderId"] as Number).toLong()
    }

    private fun orderStatus(token: String, orderId: Long) =
        rest.exchange("/orders/$orderId", HttpMethod.GET, withToken(token), Map::class.java).body!!["status"]

    private fun seatStatus(id: Long) = jdbc.queryForObject("select status from TD_EVENT_SEAT where id = ?", String::class.java, id)

    @Test
    fun `an unreachable provider fails the order after transport retries and frees the seat`() {
        val token = login("customer1", CUSTOMER_PASSWORD)
        val orderId = reserve(token, 70)

        val pay = rest.exchange("/orders/$orderId/payment", HttpMethod.POST, withToken(token), Map::class.java)
        assertThat(pay.statusCode).isEqualTo(HttpStatus.ACCEPTED)

        await().atMost(Duration.ofSeconds(10)).untilAsserted {
            assertThat(orderStatus(token, orderId)).isEqualTo("FAILED")
            assertThat(seatStatus(70)).isEqualTo("FREE")
        }
        val attempts = jdbc.queryForObject(
            "select attempts from TD_INTEGRATION_LOG where channel = 'http:payment-provider' and direction = 'OUT' and payload_ref = ?",
            Int::class.java, "order:$orderId",
        )
        assertThat(attempts).isEqualTo(4)
    }

    @Test
    fun `a PAID result on the queue sells the seats and writes the e-tickets`() {
        val token = login("customer1", CUSTOMER_PASSWORD)
        val orderId = reserve(token, 71, 72)

        jms.convertAndSend("payments.results", """{"orderId":$orderId,"outcome":"PAID","paymentRef":"pay-it-1"}""")

        await().atMost(Duration.ofSeconds(10)).untilAsserted {
            assertThat(orderStatus(token, orderId)).isEqualTo("PAID")
            assertThat(seatStatus(71)).isEqualTo("SOLD")
            assertThat(seatStatus(72)).isEqualTo("SOLD")
            val eventDir = TICKETS_DIR.resolve("1")
            assertThat(Files.list(eventDir).filter { it.fileName.toString().startsWith("$orderId-") }.count()).isEqualTo(2)
        }

        val again = rest.exchange("/orders/$orderId/payment", HttpMethod.POST, withToken(token), Map::class.java)
        assertThat(again.statusCode).isEqualTo(HttpStatus.CONFLICT)
    }

    @Test
    fun `a duplicate result is ignored`() {
        val token = login("customer2", CUSTOMER_PASSWORD)
        val orderId = reserve(token, 73)
        val result = """{"orderId":$orderId,"outcome":"FAILED","paymentRef":"pay-it-2"}"""

        jms.convertAndSend("payments.results", result)
        jms.convertAndSend("payments.results", result)

        await().atMost(Duration.ofSeconds(10)).untilAsserted {
            assertThat(orderStatus(token, orderId)).isEqualTo("FAILED")
            val handled = jdbc.queryForObject(
                "select count(*) from TD_INTEGRATION_LOG where channel = 'jms:payments.results' and payload_ref = ? and status = 'SUCCESS'",
                Int::class.java, "order:$orderId",
            )
            assertThat(handled).isEqualTo(2)
        }
        assertThat(seatStatus(73)).isEqualTo("FREE")
    }
}
