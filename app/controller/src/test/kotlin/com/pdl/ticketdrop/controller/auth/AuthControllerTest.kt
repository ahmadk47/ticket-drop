package com.pdl.ticketdrop.controller.auth

import com.pdl.ticketdrop.controller.standaloneMockMvc
import com.pdl.ticketdrop.enums.UserRole
import com.pdl.ticketdrop.exception.InvalidCredentialsException
import com.pdl.ticketdrop.formatter.auth.LoginRequestFormatter
import com.pdl.ticketdrop.formatter.auth.LoginResponseFormatter
import com.pdl.ticketdrop.service.AuthService
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import com.pdl.ticketdrop.usecase.auth.response.LoginUseCaseRes
import io.mockk.every
import io.mockk.mockk
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.post
import java.time.Instant

class AuthControllerTest {

    private val authService = mockk<AuthService>()
    private val mockMvc = standaloneMockMvc(AuthController(authService, LoginRequestFormatter(), LoginResponseFormatter()))

    @Test
    fun `returns the token for valid credentials`() {
        every { authService.login(LoginUseCaseReq("customer1", "customer-pass")) } returns
            LoginUseCaseRes("jwt-value", Instant.parse("2026-11-10T10:30:00Z"), UserRole.CUSTOMER)

        mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"customer1","password":"customer-pass"}"""
        }.andExpect {
            status { isOk() }
            jsonPath("\$.accessToken") { value("jwt-value") }
            jsonPath("\$.expiresAt") { value("2026-11-10T10:30:00Z") }
            jsonPath("\$.role") { value("CUSTOMER") }
        }
    }

    @Test
    fun `maps invalid credentials to 401`() {
        every { authService.login(any()) } throws InvalidCredentialsException()

        mockMvc.post("/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"username":"customer1","password":"nope"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("\$.detail") { value("Invalid username or password") }
        }
    }
}
