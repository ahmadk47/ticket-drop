package com.pdl.ticketdrop.launcher.config

import com.pdl.ticketdrop.dao.VenueDao
import com.pdl.ticketdrop.usecase.venue.ImportVenueUseCase
import com.pdl.ticketdrop.usecase.venue.ImportVenueUseCaseImpl
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class ImportUseCaseConfig {

    @Bean
    fun importVenueUseCase(venueDao: VenueDao): ImportVenueUseCase {
        return ImportVenueUseCaseImpl(venueDao)
    }
}
