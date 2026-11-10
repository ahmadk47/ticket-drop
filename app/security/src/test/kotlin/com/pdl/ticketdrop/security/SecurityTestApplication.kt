package com.pdl.ticketdrop.security

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.context.annotation.Bean
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RestController
import java.security.Principal
import java.time.Clock

/** Minimal app for testing SecurityConfig: the real rules in front of stub endpoints. */
@SpringBootApplication
class SecurityTestApplication {

    @Bean
    fun clock(): Clock = Clock.systemUTC()
}

@RestController
class ProbeController {

    @GetMapping("/events")
    fun events() = "public"

    @PostMapping("/events/{eventId}/reservations")
    fun reserve(@PathVariable eventId: Long, principal: Principal) = principal.name

    @GetMapping("/admin/probe")
    fun admin() = "admin"
}
