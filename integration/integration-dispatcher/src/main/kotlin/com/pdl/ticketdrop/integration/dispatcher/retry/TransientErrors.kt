package com.pdl.ticketdrop.integration.dispatcher.retry

import com.pdl.ticketdrop.exception.TicketDropException
import org.springframework.dao.TransientDataAccessException

object TransientErrors {
    fun isTransient(error: Throwable): Boolean {
        if (error is TicketDropException) {
            return false
        }
        var current: Throwable? = error
        while (current != null) {
            if (current is TransientDataAccessException) {
                return true
            }
            current = current.cause
        }
        return false
    }
}
