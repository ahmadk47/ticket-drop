package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_PromoCode
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query

interface PromoCodeRepository : JpaRepository<TD_PromoCode, Long> {
    fun findByCode(code: String): TD_PromoCode?

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        "update TD_PromoCode p set p.usedCount = p.usedCount + 1 " +
            "where p.code = :code and p.eventId = :eventId and p.usedCount < p.maxUses",
    )
    fun redeemIfAvailable(code: String, eventId: Long): Int
}
