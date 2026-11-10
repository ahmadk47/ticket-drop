package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_PromoCode
import org.springframework.data.jpa.repository.JpaRepository

interface PromoCodeRepository : JpaRepository<TD_PromoCode, Long> {
    fun findByCode(code: String): TD_PromoCode?
}
