package com.pdl.ticketdrop.dto.venue

data class SectionLayoutDto(
    val name: String,
    val priceTier: String,
    val rows: Int,
    val seatsPerRow: Int,
)

data class VenueSeatingMapDto(
    val name: String,
    val city: String,
    val sections: List<SectionLayoutDto>,
)
