package com.pdl.ticketdrop.integration.venue

import com.pdl.ticketdrop.dto.venue.SectionLayoutDto
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.integration.common.message.VenueSeatingMapMessage
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicies
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicy
import com.pdl.ticketdrop.service.VenueService
import com.pdl.ticketdrop.usecase.venue.request.ImportVenueUseCaseReq
import org.springframework.stereotype.Component
import kotlin.reflect.KClass

@Component
class VenueSeatingMapHandler(private val venueService: VenueService) : MessageHandler<VenueSeatingMapMessage> {
    override val messageType: KClass<VenueSeatingMapMessage> = VenueSeatingMapMessage::class
    override val pool: String = DispatcherPools.IMPORTS
    override val retryPolicy: RetryPolicy = RetryPolicies.transientDataErrors(2)

    override fun handle(message: VenueSeatingMapMessage) {
        val seatingMap: VenueSeatingMapDto = parse(message)
        venueService.importVenue(ImportVenueUseCaseReq(seatingMap))
    }

    fun parse(message: VenueSeatingMapMessage): VenueSeatingMapDto {
        val file: String = message.fileName
        var venueName: String? = null
        var city: String? = null
        val sections = ArrayList<SectionLayoutDto>()

        val lines: List<String> = message.content.lines()
        for (lineIndex in lines.indices) {
            val line: String = lines[lineIndex].trim()
            if (line.isEmpty() || line.startsWith("venue,")) {
                continue
            }
            val lineNumber: Int = lineIndex + 1

            val columns: List<String> = line.split(",").map { column -> column.trim() }
            if (columns.size != 6) {
                throw ValidationException("$file line $lineNumber: expected 6 columns")
            }

            if (venueName == null) {
                venueName = columns[0]
                city = columns[1]
            } else if (venueName != columns[0] || city != columns[1]) {
                throw ValidationException("$file: one venue per file")
            }

            val rows: Int = toNumber(columns[4], file, lineNumber)
            val seatsPerRow: Int = toNumber(columns[5], file, lineNumber)
            sections.add(SectionLayoutDto(columns[2], columns[3].uppercase(), rows, seatsPerRow))
        }

        if (venueName == null || city == null) {
            throw ValidationException("$file: no sections")
        }
        return VenueSeatingMapDto(venueName, city, sections)
    }

    private fun toNumber(value: String, file: String, lineNumber: Int): Int {
        val number: Int? = value.toIntOrNull()
        if (number == null) {
            throw ValidationException("$file line $lineNumber: '$value' is not a number")
        }
        return number
    }
}
