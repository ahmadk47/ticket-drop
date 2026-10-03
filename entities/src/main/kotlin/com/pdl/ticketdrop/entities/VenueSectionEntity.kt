package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table

@Entity
@Table(name = "venue_section")
class VenueSectionEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "venue_id", nullable = false)
    var venueId: Long = 0,

    @Column(nullable = false)
    var name: String = "",

    @Column(name = "price_tier", nullable = false)
    var priceTier: String = "",
)
