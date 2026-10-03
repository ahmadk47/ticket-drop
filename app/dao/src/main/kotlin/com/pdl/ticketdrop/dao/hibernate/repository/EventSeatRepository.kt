package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.EventSeatEntity
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface EventSeatRepository : JpaRepository<EventSeatEntity, Long> {

    @Query(
        "select es from EventSeatEntity es join fetch es.seat s join fetch s.section " +
            "where es.eventId = :eventId order by es.id",
    )
    fun findByEventWithSeat(eventId: Long): List<EventSeatEntity>

    @Query(
        "select es from EventSeatEntity es join fetch es.seat s join fetch s.section " +
            "where es.eventId = :eventId and es.id in :ids order by es.id",
    )
    fun findByEventAndIdsWithSeat(eventId: Long, ids: Collection<Long>): List<EventSeatEntity>

    /** Oversell guard: only one concurrent caller can move a FREE seat to HELD. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        "update EventSeatEntity es set es.status = 'HELD', es.heldBy = :heldBy, " +
            "es.holdExpiresAt = :expiresAt, es.orderId = :orderId " +
            "where es.id = :id and es.eventId = :eventId and es.status = 'FREE'",
    )
    fun holdIfFree(eventId: Long, id: Long, orderId: Long, heldBy: String, expiresAt: Instant): Int
}
