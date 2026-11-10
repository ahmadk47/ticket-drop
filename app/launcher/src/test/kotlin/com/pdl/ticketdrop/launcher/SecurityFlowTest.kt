package com.pdl.ticketdrop.launcher

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus

class SecurityFlowTest : LauncherIntegrationTest() {

    @Test
    fun `login with a wrong password is 401`() {
        val res = rest.postForEntity("/auth/login", mapOf("username" to "customer1", "password" to "wrong"), Map::class.java)

        assertThat(res.statusCode).isEqualTo(HttpStatus.UNAUTHORIZED)
    }

    @Test
    fun `admin login returns the admin role`() {
        val res = rest.postForEntity("/auth/login", mapOf("username" to "admin", "password" to ADMIN_PASSWORD), Map::class.java)

        assertThat(res.statusCode).isEqualTo(HttpStatus.OK)
        assertThat(res.body!!["role"]).isEqualTo("ADMIN")
    }

    @Test
    fun `reserving without a token is 401`() {
        val res = rest.postForEntity("/events/1/reservations", mapOf("seatIds" to listOf(50)), Map::class.java)

        assertThat(res.statusCode).isEqualTo(HttpStatus.UNAUTHORIZED)
    }

    @Test
    fun `admin cannot reserve`() {
        val res = rest.exchange(
            "/events/1/reservations", HttpMethod.POST,
            withToken(login("admin", ADMIN_PASSWORD), mapOf("seatIds" to listOf(51))), Map::class.java,
        )

        assertThat(res.statusCode).isEqualTo(HttpStatus.FORBIDDEN)
    }

    @Test
    fun `customer is kept out of the admin area`() {
        val customer = rest.exchange("/admin/anything", HttpMethod.GET, withToken(login("customer1", CUSTOMER_PASSWORD)), Map::class.java)
        // No admin endpoint exists yet (Phase 3), so an admin gets past security and hits 404.
        val admin = rest.exchange("/admin/anything", HttpMethod.GET, withToken(login("admin", ADMIN_PASSWORD)), Map::class.java)

        assertThat(customer.statusCode).isEqualTo(HttpStatus.FORBIDDEN)
        assertThat(admin.statusCode).isEqualTo(HttpStatus.NOT_FOUND)
    }
}
