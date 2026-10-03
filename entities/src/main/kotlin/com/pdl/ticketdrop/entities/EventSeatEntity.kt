package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "event_seat")
class EventSeatEntity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(name = "event_id", nullable = false)
    var eventId: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seat_id", nullable = false)
    var seat: SeatEntity? = null,

    @Column(nullable = false)
    var status: String = "FREE",

    @Column(name = "held_by")
    var heldBy: String? = null,

    @Column(name = "hold_expires_at")
    var holdExpiresAt: Instant? = null,

    @Column(name = "order_id")
    var orderId: Long? = null,
)
