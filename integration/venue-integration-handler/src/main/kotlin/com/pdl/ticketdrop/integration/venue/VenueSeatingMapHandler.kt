package com.pdl.ticketdrop.integration.venue

import com.pdl.ticketdrop.dto.venue.SectionLayoutDto
import com.pdl.ticketdrop.dto.venue.VenueSeatingMapDto
import com.pdl.ticketdrop.exception.ValidationException
import com.pdl.ticketdrop.integration.common.message.VenueSeatingMapMessage
import com.pdl.ticketdrop.integration.dispatcher.config.DispatcherPools
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import com.pdl.ticketdrop.integration.dispatcher.retry.RetryPolicies
import com.pdl.ticketdrop.service.VenueService
import com.pdl.ticketdrop.usecase.venue.request.ImportVenueUseCaseReq
import org.springframework.stereotype.Component

/** CSV: venue,city,section,priceTier,rows,seatsPerRow — one line per section of a single venue. */
@Component
class VenueSeatingMapHandler(private val venueService: VenueService) : MessageHandler<VenueSeatingMapMessage> {
    override val messageType = VenueSeatingMapMessage::class
    override val pool = DispatcherPools.IMPORTS
    override val retryPolicy = RetryPolicies.transientDataErrors(maxAttempts = 2)

    override fun handle(message: VenueSeatingMapMessage) {
        venueService.importVenue(ImportVenueUseCaseReq(parse(message)))
    }

    fun parse(message: VenueSeatingMapMessage): VenueSeatingMapDto {
        val rows = message.content.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }
            .filterNot { it.startsWith("venue,") }
            .mapIndexed { index, line -> index to line.split(",").map { it.trim() } }
            .toList()
        if (rows.isEmpty()) throw ValidationException("${message.fileName}: no sections")
        rows.forEach { (index, cols) -> if (cols.size != 6) throw ValidationException("${message.fileName} line ${index + 2}: expected 6 columns") }
        val venues = rows.map { (_, cols) -> cols[0] to cols[1] }.toSet()
        if (venues.size != 1) throw ValidationException("${message.fileName}: one venue per file, found $venues")
        val (name, city) = venues.single()
        return VenueSeatingMapDto(name, city, rows.map { (index, cols) ->
            SectionLayoutDto(cols[2], cols[3].uppercase(), int(cols[4], message, index), int(cols[5], message, index))
        })
    }

    private fun int(value: String, message: VenueSeatingMapMessage, index: Int) =
        value.toIntOrNull() ?: throw ValidationException("${message.fileName} line ${index + 2}: '$value' is not a number")
}
