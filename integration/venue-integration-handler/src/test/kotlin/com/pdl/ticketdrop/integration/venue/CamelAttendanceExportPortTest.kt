package com.pdl.ticketdrop.integration.venue

import com.pdl.ticketdrop.dto.admin.AttendanceLineDto
import org.apache.camel.impl.DefaultCamelContext
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

class CamelAttendanceExportPortTest {

    @TempDir
    lateinit var dir: Path

    @Test
    fun `writes the attendance csv`() {
        DefaultCamelContext().use { context ->
            context.start()
            CamelAttendanceExportPort(context.createProducerTemplate(), "file:$dir")
                .export(1, listOf(AttendanceLineDto("VIP", "A", 2), AttendanceLineDto("VIP", "A", 3)))
        }

        assertThat(Files.readString(dir.resolve("attendance-event-1.csv"))).isEqualTo("section,row,seat\nVIP,A,2\nVIP,A,3\n")
    }
}
