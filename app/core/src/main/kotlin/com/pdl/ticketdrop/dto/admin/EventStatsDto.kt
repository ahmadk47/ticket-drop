package com.pdl.ticketdrop.dto.admin

data class EventStatsDto(val eventId: Long, val free: Long, val held: Long, val sold: Long) {
    val total: Long
        get() {
            return free + held + sold
        }
}
