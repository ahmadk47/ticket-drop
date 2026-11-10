package com.pdl.ticketdrop.usecase.auth

import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.enums.UserRole
import com.pdl.ticketdrop.exception.InvalidCredentialsException
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.fakedao.user.FakeUserDao
import com.pdl.ticketdrop.fakeport.auth.FakePasswordVerifier
import com.pdl.ticketdrop.fakeport.auth.FakeTokenIssuer
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant

class LoginUseCaseImplTest {

    private val expiresAt = Instant.parse("2026-11-10T10:30:00Z")
    private val useCase = LoginUseCaseImpl(
        FakeUserDao(UserDto(1, "alice", "hash:secret", UserRole.CUSTOMER)),
        FakePasswordVerifier(),
        FakeTokenIssuer(expiresAt),
    )

    @Test
    fun `returns a token and role for valid credentials`() {
        val res = useCase.execute(LoginUseCaseReq("alice", "secret"))

        assertThat(res.accessToken).isEqualTo("token-for-alice")
        assertThat(res.expiresAt).isEqualTo(expiresAt)
        assertThat(res.role).isEqualTo(UserRole.CUSTOMER)
    }

    @Test
    fun `rejects a wrong password`() {
        assertThatThrownBy { useCase.execute(LoginUseCaseReq("alice", "wrong")) }
            .isInstanceOf(InvalidCredentialsException::class.java)
            .hasMessage("Invalid username or password")
    }

    @Test
    fun `rejects an unknown user with the same message`() {
        assertThatThrownBy { useCase.execute(LoginUseCaseReq("mallory", "secret")) }
            .isInstanceOf(InvalidCredentialsException::class.java)
            .hasMessage("Invalid username or password")
    }

    @Test
    fun `requires username and password`() {
        assertThatThrownBy { useCase.execute(LoginUseCaseReq(" ", "")) }
            .isInstanceOf(ValidationException::class.java)
            .hasMessage("username and password are required")
    }
}
