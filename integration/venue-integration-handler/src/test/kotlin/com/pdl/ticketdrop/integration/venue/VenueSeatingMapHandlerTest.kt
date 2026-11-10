package com.pdl.ticketdrop.integration.venue

import com.pdl.ticketdrop.dto.venue.SectionLayoutDto
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.integration.common.message.VenueSeatingMapMessage
import com.pdl.ticketdrop.service.VenueService
import com.pdl.ticketdrop.usecase.venue.request.ImportVenueUseCaseReq
import com.pdl.ticketdrop.usecase.venue.response.ImportVenueUseCaseRes
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class VenueSeatingMapHandlerTest {

    private val service = mockk<VenueService> { every { importVenue(any()) } returns ImportVenueUseCaseRes(2, true, 220) }
    private val handler = VenueSeatingMapHandler(service)

    @Test
    fun `turns the csv into a seating map`() {
        handler.handle(
            VenueSeatingMapMessage(
                "riverside.csv",
                "venue,city,section,priceTier,rows,seatsPerRow\nRiverside Hall,Aqaba,Stalls,standard,10,20\nRiverside Hall,Aqaba,Balcony,VIP,2,10\n",
            ),
        )

        verify {
            service.importVenue(
                ImportVenueUseCaseReq(
                    VenueSeatingMapDto("Riverside Hall", "Aqaba", listOf(SectionLayoutDto("Stalls", "STANDARD", 10, 20), SectionLayoutDto("Balcony", "VIP", 2, 10))),
                ),
            )
        }
    }

    @Test
    fun `rejects mixed venues and bad numbers`() {
        assertThatThrownBy { handler.handle(VenueSeatingMapMessage("x.csv", "A,Amman,S,VIP,1,1\nB,Amman,S,VIP,1,1")) }
            .isInstanceOf(ValidationException::class.java)
        assertThatThrownBy { handler.handle(VenueSeatingMapMessage("y.csv", "A,Amman,S,VIP,ten,1")) }
            .isInstanceOf(ValidationException::class.java).hasMessageContaining("ten")
    }
}
