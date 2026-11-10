package com.pdl.ticketdrop.integration.pipeline

import com.pdl.ticketdrop.service.HoldService
import com.pdl.ticketdrop.usecase.hold.response.ReleaseExpiredHoldsUseCaseRes
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.apache.camel.impl.DefaultCamelContext
import org.junit.jupiter.api.Test
import java.util.Properties

class HoldExpiryRouteTest {

    @Test
    fun `releases expired holds on every tick`() {
        val holdService = mockk<HoldService> { every { releaseExpiredHolds() } returns ReleaseExpiredHoldsUseCaseRes(listOf(3)) }

        DefaultCamelContext().use { context ->
            context.propertiesComponent.setInitialProperties(
                Properties().apply {
                    put("ticketdrop.holds.expiry-check-period", "20")
                    put("ticketdrop.holds.expiry-check-delay", "0")
                },
            )
            context.addRoutes(HoldExpiryRoute(holdService))
            context.start()
            verify(timeout = 2000, atLeast = 2) { holdService.releaseExpiredHolds() }
        }
    }
}
