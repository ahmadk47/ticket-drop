package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "event")
class EventEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "venue_id", nullable = false)
    var venueId: Long = 0,

    @Column(nullable = false)
    var name: String = "",

    @Column(name = "starts_at", nullable = false)
    var startsAt: Instant = Instant.EPOCH,

    @Column(name = "sale_opens_at", nullable = false)
    var saleOpensAt: Instant = Instant.EPOCH,

    @Column(nullable = false)
    var status: String = "DRAFT",
)
