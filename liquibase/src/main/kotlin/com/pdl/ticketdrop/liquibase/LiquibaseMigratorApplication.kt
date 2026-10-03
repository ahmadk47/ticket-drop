package com.pdl.ticketdrop.liquibase

import org.springframework.boot.WebApplicationType
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.builder.SpringApplicationBuilder

@SpringBootApplication
class LiquibaseMigratorApplication

fun main(args: Array<String>) {
    SpringApplicationBuilder(LiquibaseMigratorApplication::class.java)
        .web(WebApplicationType.NONE)
        .properties(
            "spring.liquibase.change-log=classpath:db/changelog/db.changelog-master.yaml",
        )
        .run(*args)
        .close()
}
