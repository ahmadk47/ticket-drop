package com.pdl.ticketdrop.launcher

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.autoconfigure.domain.EntityScan
import org.springframework.boot.runApplication
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

@SpringBootApplication(
    scanBasePackages = [
        "com.pdl.ticketdrop.launcher",
        "com.pdl.ticketdrop.controller",
        "com.pdl.ticketdrop.formatter",
        "com.pdl.ticketdrop.service",
        "com.pdl.ticketdrop.dao",
        "com.pdl.ticketdrop.security",
        "com.pdl.ticketdrop.integration",
    ],
)
@EnableJpaRepositories("com.pdl.ticketdrop.dao.hibernate.repository")
@EntityScan("com.pdl.ticketdrop.entities")
class TicketDropApplication

fun main(args: Array<String>) {
    runApplication<TicketDropApplication>(*args)
}
