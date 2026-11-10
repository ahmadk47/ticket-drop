package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "TD_PROMO_CODE")
class TD_PromoCode(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "event_id", nullable = false)
    var eventId: Long = 0,

    @Column(nullable = false, unique = true)
    var code: String = "",

    @Column(name = "discount_pct", nullable = false)
    var discountPct: Int = 0,

    @Column(name = "max_uses", nullable = false)
    var maxUses: Int = 0,

    @Column(name = "used_count", nullable = false)
    var usedCount: Int = 0,
)
