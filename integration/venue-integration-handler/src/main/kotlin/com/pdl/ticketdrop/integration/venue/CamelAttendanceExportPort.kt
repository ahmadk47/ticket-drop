package com.pdl.ticketdrop.integration.venue

import com.pdl.ticketdrop.dto.admin.AttendanceLineDto
import com.pdl.ticketdrop.port.AttendanceExportPort
import org.apache.camel.Exchange
import org.apache.camel.ProducerTemplate
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component

/** Uploads attendance-event-<id>.csv to the venues' SFTP outbox. */
@Component
class CamelAttendanceExportPort(
    private val producerTemplate: ProducerTemplate,
    @Value("\${ticketdrop.venues.outbound-uri}") private val outboundUri: String,
) : AttendanceExportPort {

    override fun export(eventId: Long, lines: List<AttendanceLineDto>) {
        val csv = buildString {
            appendLine("section,row,seat")
            lines.forEach { appendLine("${it.section},${it.rowLabel},${it.seatNumber}") }
        }
        producerTemplate.sendBodyAndHeader(outboundUri, csv, Exchange.FILE_NAME, "attendance-event-$eventId.csv")
    }
}
