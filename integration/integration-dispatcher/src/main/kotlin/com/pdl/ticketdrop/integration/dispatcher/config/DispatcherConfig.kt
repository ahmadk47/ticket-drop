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
import java.util.concurrent.Executor
import java.util.concurrent.ThreadPoolExecutor

@Configuration
class DispatcherConfig {

    @Bean(DispatcherPools.PAYMENTS_BEAN)
    fun paymentsPool(): ThreadPoolTaskExecutor {
        return pool("payments-", 8, 500)
    }

    @Bean(DispatcherPools.IMPORTS_BEAN)
    fun importsPool(): ThreadPoolTaskExecutor {
        return pool("imports-", 2, 1000)
    }

    @Bean
    fun messageDispatcher(
        handlers: ObjectProvider<MessageHandler<*>>,
        @Qualifier(DispatcherPools.PAYMENTS_BEAN) paymentsPool: ThreadPoolTaskExecutor,
        @Qualifier(DispatcherPools.IMPORTS_BEAN) importsPool: ThreadPoolTaskExecutor,
        integrationLogDao: IntegrationLogDao,
        deadLetterPort: DeadLetterPort,
    ): MessageDispatcher {
        val handlerList: List<MessageHandler<*>> = handlers.orderedStream().toList()

        val pools = HashMap<String, Executor>()
        pools[DispatcherPools.PAYMENTS] = paymentsPool
        pools[DispatcherPools.IMPORTS] = importsPool

        return MessageDispatcher(handlerList, pools, integrationLogDao, deadLetterPort)
    }

    private fun pool(prefix: String, threads: Int, queue: Int): ThreadPoolTaskExecutor {
        val executor = ThreadPoolTaskExecutor()
        executor.corePoolSize = threads
        executor.maxPoolSize = threads
        executor.queueCapacity = queue
        executor.setThreadNamePrefix(prefix)
        executor.setRejectedExecutionHandler(ThreadPoolExecutor.CallerRunsPolicy())
        executor.setWaitForTasksToCompleteOnShutdown(true)
        return executor
    }
}
