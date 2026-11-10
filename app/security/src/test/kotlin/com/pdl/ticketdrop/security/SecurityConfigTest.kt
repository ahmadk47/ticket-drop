package com.pdl.ticketdrop.security

import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.enums.UserRole
import com.pdl.ticketdrop.port.TokenIssuerPort
import com.pdl.ticketdrop.testsupport.TestKeyStores
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.options
import org.springframework.test.web.servlet.post
import java.nio.file.Files

@SpringBootTest(classes = [SecurityTestApplication::class])
@AutoConfigureMockMvc
class SecurityConfigTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val tokenIssuer: TokenIssuerPort,
) {

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun jwtKeystore(registry: DynamicPropertyRegistry) {
            val path = TestKeyStores.createJwtKeyStore(Files.createTempDirectory("security-test"))
            registry.add("ticketdrop.jwt.keystore-path") { path.toString() }
            registry.add("ticketdrop.jwt.keystore-password") { TestKeyStores.STORE_PASSWORD }
            registry.add("ticketdrop.jwt.key-password") { TestKeyStores.KEY_PASSWORD }
        }
    }

    private fun bearer(role: UserRole) = "Bearer " + tokenIssuer.issue(UserDto(1, "alice", "unused", role)).token

    @Test
    fun `event browsing is public`() {
        mockMvc.get("/events").andExpect { status { isOk() } }
    }

    @Test
    fun `reserving needs a token`() {
        mockMvc.post("/events/1/reservations").andExpect { status { isUnauthorized() } }
        mockMvc.post("/events/1/reservations") { header("Authorization", "Bearer not-a-jwt") }
            .andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `customer can reserve and the principal is the token subject`() {
        mockMvc.post("/events/1/reservations") { header("Authorization", bearer(UserRole.CUSTOMER)) }
            .andExpect {
                status { isOk() }
                content { string("alice") }
            }
    }

    @Test
    fun `admin cannot reserve`() {
        mockMvc.post("/events/1/reservations") { header("Authorization", bearer(UserRole.ADMIN)) }
            .andExpect { status { isForbidden() } }
    }

    @Test
    fun `admin area is for admins only`() {
        mockMvc.get("/admin/probe") { header("Authorization", bearer(UserRole.CUSTOMER)) }
            .andExpect { status { isForbidden() } }
        mockMvc.get("/admin/probe") { header("Authorization", bearer(UserRole.ADMIN)) }
            .andExpect { status { isOk() } }
    }

    @Test
    fun `cors preflight is allowed from the angular dev origin`() {
        mockMvc.options("/events/1/reservations") {
            header("Origin", "http://localhost:4200")
            header("Access-Control-Request-Method", "POST")
            header("Access-Control-Request-Headers", "Authorization, Content-Type")
        }.andExpect {
            status { isOk() }
            header { string("Access-Control-Allow-Origin", "http://localhost:4200") }
        }
    }

    @Test
    fun `cors preflight is rejected from other origins`() {
        mockMvc.options("/events/1/reservations") {
            header("Origin", "http://evil.example")
            header("Access-Control-Request-Method", "POST")
        }.andExpect { status { isForbidden() } }
    }
}
