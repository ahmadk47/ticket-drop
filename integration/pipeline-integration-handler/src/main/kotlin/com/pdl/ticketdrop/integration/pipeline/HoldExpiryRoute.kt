package com.pdl.ticketdrop.integration.pipeline

import com.pdl.ticketdrop.service.HoldService
import org.apache.camel.builder.RouteBuilder
import org.springframework.stereotype.Component

@Component
class HoldExpiryRoute(private val holdService: HoldService) : RouteBuilder() {

    override fun configure() {
        from("timer:hold-expiry?period={{ticketdrop.holds.expiry-check-period:10s}}&delay={{ticketdrop.holds.expiry-check-delay:10s}}")
            .routeId("hold-expiry")
            .process { exchange ->
                val expired: List<Long> = holdService.releaseExpiredHolds().expiredOrderIds
                if (expired.isNotEmpty()) {
                    log.info("Expired orders {}", expired)
                }
                exchange.message.body = expired.size
            }
    }
}
