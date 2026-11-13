package com.pdl.ticketdrop.launcher.config

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.EventSeatDao
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCase
import com.pdl.ticketdrop.usecase.event.GetEventSeatsUseCaseImpl
import com.pdl.ticketdrop.usecase.event.GetEventUseCase
import com.pdl.ticketdrop.usecase.event.GetEventUseCaseImpl
import com.pdl.ticketdrop.usecase.event.ListEventsUseCase
import com.pdl.ticketdrop.usecase.event.ListEventsUseCaseImpl
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class EventUseCaseConfig {

    @Bean
    fun listEventsUseCase(eventDao: EventDao): ListEventsUseCase {
        return ListEventsUseCaseImpl(eventDao)
    }

    @Bean
    fun getEventUseCase(eventDao: EventDao): GetEventUseCase {
        return GetEventUseCaseImpl(eventDao)
    }

    @Bean
    fun getEventSeatsUseCase(getEventUseCase: GetEventUseCase, eventSeatDao: EventSeatDao): GetEventSeatsUseCase {
        return GetEventSeatsUseCaseImpl(getEventUseCase, eventSeatDao)
    }
}
