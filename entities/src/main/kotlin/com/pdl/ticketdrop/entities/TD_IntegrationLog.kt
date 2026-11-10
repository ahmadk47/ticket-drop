package com.pdl.ticketdrop.entities

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

@Entity
@Table(name = "TD_INTEGRATION_LOG")
class TD_IntegrationLog(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    var id: Long? = null,

    @Column(nullable = false)
    var channel: String = "",

    @Column(nullable = false)
    var direction: String = "",

    @Column(name = "payload_ref")
    var payloadRef: String? = null,

    @Column(nullable = false)
    var status: String = "",

    @Column
    var error: String? = null,

    @Column(nullable = false)
    var attempts: Int = 1,

    /** Filled by the database default. */
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    var createdAt: Instant? = null,
)
