package com.pdl.ticketdrop.usecase.venue

import com.pdl.ticketdrop.dto.venue.SectionLayoutDto
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.fakedao.venue.FakeVenueDao
import com.pdl.ticketdrop.usecase.venue.request.ImportVenueUseCaseReq
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class ImportVenueUseCaseImplTest {

    private val venueDao = FakeVenueDao()
    private val useCase = ImportVenueUseCaseImpl(venueDao)
    private val map = VenueSeatingMapDto(
        "Riverside Hall", "Aqaba",
        listOf(SectionLayoutDto("Stalls", "STANDARD", 10, 20), SectionLayoutDto("Balcony", "VIP", 2, 10)),
    )

    @Test
    fun `creates a new venue once`() {
        val first = useCase.execute(ImportVenueUseCaseReq(map))
        val second = useCase.execute(ImportVenueUseCaseReq(map))

        assertThat(first.created).isTrue()
        assertThat(first.seatCount).isEqualTo(220)
        assertThat(second.created).isFalse()
        assertThat(second.venueId).isEqualTo(first.venueId)
        assertThat(venueDao.created).hasSize(1)
    }

    @Test
    fun `rejects impossible layouts`() {
        fun bad(section: SectionLayoutDto) = ImportVenueUseCaseReq(map.copy(sections = listOf(section)))
        assertThatThrownBy { useCase.execute(bad(SectionLayoutDto("A", "VIP", 27, 10))) }.isInstanceOf(ValidationException::class.java)
        assertThatThrownBy { useCase.execute(bad(SectionLayoutDto("A", "VIP", 1, 0))) }.isInstanceOf(ValidationException::class.java)
        assertThatThrownBy { useCase.execute(ImportVenueUseCaseReq(map.copy(sections = emptyList()))) }
            .isInstanceOf(ValidationException::class.java)
    }
}
