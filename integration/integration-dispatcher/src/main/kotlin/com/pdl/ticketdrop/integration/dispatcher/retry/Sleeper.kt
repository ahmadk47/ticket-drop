package com.pdl.ticketdrop.integration.dispatcher.retry

import java.time.Duration

fun interface Sleeper {
    fun sleep(duration: Duration)
}

object ThreadSleeper : Sleeper {
    override fun sleep(duration: Duration) {
        Thread.sleep(duration.toMillis())
    }
}
