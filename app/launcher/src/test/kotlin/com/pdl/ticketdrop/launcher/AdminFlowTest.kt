package com.pdl.ticketdrop.launcher

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import java.nio.file.Files

class AdminFlowTest : LauncherIntegrationTest() {

    @Test
    fun `admin sees stats and the integration log and can export attendance`() {
        val admin = login("admin", ADMIN_PASSWORD)

        val stats = rest.exchange("/admin/events/1/stats", HttpMethod.GET, withToken(admin), Map::class.java)
        assertThat(stats.statusCode).isEqualTo(HttpStatus.OK)
        assertThat((stats.body!!["total"] as Number).toInt()).isEqualTo(400)

        val log = rest.exchange("/admin/integration-log?limit=5", HttpMethod.GET, withToken(admin), List::class.java)
        assertThat(log.statusCode).isEqualTo(HttpStatus.OK)

        val export = rest.exchange("/admin/events/1/attendance-export", HttpMethod.POST, withToken(admin), Map::class.java)
        assertThat(export.statusCode).isEqualTo(HttpStatus.ACCEPTED)
        assertThat(Files.readString(ATTENDANCE_DIR.resolve("attendance-event-1.csv"))).startsWith("section,row,seat")
    }

    @Test
    fun `customers cannot use the admin endpoints`() {
        val customer = login("customer1", CUSTOMER_PASSWORD)

        assertThat(rest.exchange("/admin/events/1/stats", HttpMethod.GET, withToken(customer), Map::class.java).statusCode)
            .isEqualTo(HttpStatus.FORBIDDEN)
    }
}
