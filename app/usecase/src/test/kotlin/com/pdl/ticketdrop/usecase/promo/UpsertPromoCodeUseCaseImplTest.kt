package com.pdl.ticketdrop.usecase.promo

import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.enums.EventStatus
import com.pdl.ticketdrop.exception.NotFoundException
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.fakedao.event.FakeEventDao
import com.pdl.ticketdrop.fakedao.promo.FakePromoCodeDao
import com.pdl.ticketdrop.usecase.promo.request.UpsertPromoCodeUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant

class UpsertPromoCodeUseCaseImplTest {

    private val promoDao = FakePromoCodeDao()
    private val useCase = UpsertPromoCodeUseCaseImpl(
        FakeEventDao(EventDto(1, 1, "Launch Night", Instant.EPOCH, Instant.EPOCH, EventStatus.ON_SALE)),
        promoDao,
    )

    @Test
    fun `creates then updates a code`() {
        assertThat(useCase.execute(UpsertPromoCodeUseCaseReq(1, "EARLY-10", 10, 100)).created).isTrue()
        assertThat(useCase.execute(UpsertPromoCodeUseCaseReq(1, "EARLY-10", 15, 50)).created).isFalse()
        assertThat(promoDao.findByCode("EARLY-10")!!.discountPct).isEqualTo(15)
    }

    @Test
    fun `rejects bad codes, discounts and unknown events`() {
        assertThatThrownBy { useCase.execute(UpsertPromoCodeUseCaseReq(1, "x", 10, 1)) }.isInstanceOf(ValidationException::class.java)
        assertThatThrownBy { useCase.execute(UpsertPromoCodeUseCaseReq(1, "BIG", 95, 1)) }.isInstanceOf(ValidationException::class.java)
        assertThatThrownBy { useCase.execute(UpsertPromoCodeUseCaseReq(1, "ZERO", 10, 0)) }.isInstanceOf(ValidationException::class.java)
        assertThatThrownBy { useCase.execute(UpsertPromoCodeUseCaseReq(9, "OTHER", 10, 1)) }.isInstanceOf(NotFoundException::class.java)
    }
}
