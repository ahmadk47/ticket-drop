package com.pdl.ticketdrop.integration.file

import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import com.pdl.ticketdrop.dto.ticket.ETicketDto
import org.apache.camel.impl.DefaultCamelContext
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class CamelTicketExportPortTest {

    @TempDir
    lateinit var dir: Path

    @Test
    fun `writes one json file per ticket under the event folder`() {
        DefaultCamelContext().use { context ->
            context.start()
            val port = CamelTicketExportPort(context.createProducerTemplate(), jacksonObjectMapper(), dir.toString())

            port.export(
                listOf(
                    ETicketDto("AAAAAAAAAAAA", 5, 1, 10, "VIP", "A", 1, "alice"),
                    ETicketDto("BBBBBBBBBBBB", 5, 1, 11, "VIP", "A", 2, "alice"),
                ),
            )
        }

        val files = Files.list(dir.resolve("1")).map { it.fileName.toString() }.sorted().toList()
        assertThat(files).containsExactly("5-AAAAAAAAAAAA.json", "5-BBBBBBBBBBBB.json")
        assertThat(Files.readString(dir.resolve("1/5-AAAAAAAAAAAA.json"))).contains("\"seatNumber\":1", "\"customerRef\":\"alice\"")
    }
}
