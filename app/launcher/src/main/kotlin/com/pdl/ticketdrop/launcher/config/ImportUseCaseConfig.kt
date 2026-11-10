package com.pdl.ticketdrop.launcher.config

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.PromoCodeDao
import com.pdl.ticketdrop.dao.VenueDao
import com.pdl.ticketdrop.usecase.promo.UpsertPromoCodeUseCase
import com.pdl.ticketdrop.usecase.promo.UpsertPromoCodeUseCaseImpl
import com.pdl.ticketdrop.usecase.venue.ImportVenueUseCase
import com.pdl.ticketdrop.usecase.venue.ImportVenueUseCaseImpl
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration
class ImportUseCaseConfig {

    @Bean
    fun upsertPromoCodeUseCase(eventDao: EventDao, promoCodeDao: PromoCodeDao): UpsertPromoCodeUseCase =
        UpsertPromoCodeUseCaseImpl(eventDao, promoCodeDao)

    @Bean
    fun importVenueUseCase(venueDao: VenueDao): ImportVenueUseCase = ImportVenueUseCaseImpl(venueDao)
}
