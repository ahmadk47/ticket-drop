package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_EventSeat
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface EventSeatRepository : JpaRepository<TD_EventSeat, Long> {

    @Query(
        "select es from TD_EventSeat es join fetch es.seat s join fetch s.section " +
            "where es.eventId = :eventId order by es.id",
    )
    fun findByEventWithSeat(eventId: Long): List<TD_EventSeat>

    @Query(
        "select es from TD_EventSeat es join fetch es.seat s join fetch s.section " +
            "where es.eventId = :eventId and es.id in :ids order by es.id",
    )
    fun findByEventAndIdsWithSeat(eventId: Long, ids: Collection<Long>): List<TD_EventSeat>

    /** Oversell guard: only one concurrent caller can move a FREE seat to HELD. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        "update TD_EventSeat es set es.status = 'HELD', es.heldBy = :heldBy, " +
            "es.holdExpiresAt = :expiresAt, es.orderId = :orderId " +
            "where es.id = :id and es.eventId = :eventId and es.status = 'FREE'",
    )
    fun holdIfFree(eventId: Long, id: Long, orderId: Long, heldBy: String, expiresAt: Instant): Int

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update TD_EventSeat es set es.status = 'SOLD' where es.orderId = :orderId and es.status = 'HELD'")
    fun markSoldForOrder(orderId: Long): Int

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        "update TD_EventSeat es set es.status = 'FREE', es.heldBy = null, es.holdExpiresAt = null, es.orderId = null " +
            "where es.orderId = :orderId and es.status = 'HELD'",
    )
    fun releaseForOrder(orderId: Long): Int

    @Query("select distinct es.orderId from TD_EventSeat es where es.status = 'HELD' and es.holdExpiresAt < :now")
    fun findOrderIdsWithExpiredHolds(now: Instant): List<Long>

    @Query("select es.status, count(es) from TD_EventSeat es where es.eventId = :eventId group by es.status")
    fun countByStatus(eventId: Long): List<Array<Any>>
}
