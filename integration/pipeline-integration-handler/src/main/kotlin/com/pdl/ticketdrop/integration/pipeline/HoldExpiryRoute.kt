package com.pdl.ticketdrop.integration.pipeline

import com.pdl.ticketdrop.service.HoldService
import org.apache.camel.builder.RouteBuilder
import org.springframework.stereotype.Component

/** Periodically expires unpaid orders whose 5-minute seat hold ran out. */
@Component
class HoldExpiryRoute(private val holdService: HoldService) : RouteBuilder() {

    override fun configure() {
        from("timer:hold-expiry?period={{ticketdrop.holds.expiry-check-period:10s}}&delay={{ticketdrop.holds.expiry-check-delay:10s}}")
            .routeId(ROUTE_ID)
            .process { exchange ->
                val expired = holdService.releaseExpiredHolds().expiredOrderIds
                if (expired.isNotEmpty()) log.info("Expired orders {}", expired)
                exchange.message.body = expired.size
            }
    }

    companion object {
        const val ROUTE_ID = "hold-expiry"
    }
}
