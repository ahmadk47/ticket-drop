package com.pdl.ticketdrop.validation

fun interface Validator<T> {
    /** Throws a TicketDropException when the target is invalid. */
    fun validate(target: T)
}
