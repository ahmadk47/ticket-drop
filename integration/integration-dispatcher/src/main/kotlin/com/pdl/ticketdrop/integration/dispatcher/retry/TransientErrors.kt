package com.pdl.ticketdrop.integration.dispatcher.retry

import com.pdl.ticketdrop.exception.TicketDropException
import org.springframework.dao.TransientDataAccessException

object TransientErrors {
    /** True when the error or any of its causes is a transient data access problem (deadlock, lock timeout, ...). */
    fun isTransient(error: Throwable): Boolean {
        if (error is TicketDropException) return false
        return generateSequence(error) { it.cause }.any { it is TransientDataAccessException }
    }
}
