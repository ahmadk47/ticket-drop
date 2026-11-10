package com.pdl.ticketdrop.integration.dispatcher.config

import com.pdl.ticketdrop.dao.IntegrationLogDao
import com.pdl.ticketdrop.integration.common.deadletter.DeadLetterPort
import com.pdl.ticketdrop.integration.dispatcher.MessageDispatcher
import com.pdl.ticketdrop.integration.dispatcher.handler.MessageHandler
import org.springframework.beans.factory.ObjectProvider
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import java.util.concurrent.ThreadPoolExecutor

@Configuration
class DispatcherConfig {

    @Bean(DispatcherPools.PAYMENTS_BEAN)
    fun paymentsPool() = pool("payments-", threads = 8, queue = 500)

    @Bean(DispatcherPools.IMPORTS_BEAN)
    fun importsPool() = pool("imports-", threads = 2, queue = 1000)

    @Bean
    fun messageDispatcher(
        handlers: ObjectProvider<MessageHandler<*>>,
        @Qualifier(DispatcherPools.PAYMENTS_BEAN) paymentsPool: ThreadPoolTaskExecutor,
        @Qualifier(DispatcherPools.IMPORTS_BEAN) importsPool: ThreadPoolTaskExecutor,
        integrationLogDao: IntegrationLogDao,
        deadLetterPort: DeadLetterPort,
    ) = MessageDispatcher(
        handlers.orderedStream().toList(),
        mapOf(DispatcherPools.PAYMENTS to paymentsPool, DispatcherPools.IMPORTS to importsPool),
        integrationLogDao,
        deadLetterPort,
    )

    /** Fixed size; when the queue is full the submitting thread runs the task itself (backpressure). */
    private fun pool(prefix: String, threads: Int, queue: Int) = ThreadPoolTaskExecutor().apply {
        corePoolSize = threads
        maxPoolSize = threads
        queueCapacity = queue
        setThreadNamePrefix(prefix)
        setRejectedExecutionHandler(ThreadPoolExecutor.CallerRunsPolicy())
        setWaitForTasksToCompleteOnShutdown(true)
    }
}
