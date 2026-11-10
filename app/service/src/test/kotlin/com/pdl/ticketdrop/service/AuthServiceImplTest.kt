package com.pdl.ticketdrop.service

import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.enums.UserRole
import com.pdl.ticketdrop.fakedao.user.FakeUserDao
import com.pdl.ticketdrop.fakeport.auth.FakePasswordVerifier
import com.pdl.ticketdrop.fakeport.auth.FakeTokenIssuer
import com.pdl.ticketdrop.usecase.auth.LoginUseCaseImpl
import com.pdl.ticketdrop.usecase.auth.request.LoginUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Instant

class AuthServiceImplTest {

    @Test
    fun `delegates login to the use case`() {
        val service = AuthServiceImpl(
            LoginUseCaseImpl(
                FakeUserDao(UserDto(1, "admin", "hash:pw", UserRole.ADMIN)),
                FakePasswordVerifier(),
                FakeTokenIssuer(Instant.EPOCH),
            ),
        )

        assertThat(service.login(LoginUseCaseReq("admin", "pw")).role).isEqualTo(UserRole.ADMIN)
    }
}
