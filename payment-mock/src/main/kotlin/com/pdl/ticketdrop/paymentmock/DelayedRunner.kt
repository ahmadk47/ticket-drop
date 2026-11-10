package com.pdl.ticketdrop.paymentmock

import org.springframework.stereotype.Component
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

fun interface DelayedRunner {
    fun runAfter(delay: Duration, task: () -> Unit)
}

@Component
class ScheduledDelayedRunner : DelayedRunner {
    private val scheduler = Executors.newScheduledThreadPool(2)

    override fun runAfter(delay: Duration, task: () -> Unit) {
        scheduler.schedule(task, delay.toMillis(), TimeUnit.MILLISECONDS)
    }
}
