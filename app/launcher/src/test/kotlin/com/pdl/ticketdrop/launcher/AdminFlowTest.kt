package com.pdl.ticketdrop.launcher

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus

class AdminFlowTest : LauncherIntegrationTest() {

    @Test
    fun `admin sees stats and the integration log`() {
        val stats = rest.exchange("/admin/events/1/stats", HttpMethod.GET, json(), Map::class.java)
        assertThat(stats.statusCode).isEqualTo(HttpStatus.OK)
        assertThat((stats.body!!["total"] as Number).toInt()).isEqualTo(400)

        val log = rest.exchange("/admin/integration-log?limit=5", HttpMethod.GET, json(), List::class.java)
        assertThat(log.statusCode).isEqualTo(HttpStatus.OK)
    }
}
