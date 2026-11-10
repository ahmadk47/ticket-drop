package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_CustomerOrder
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface CustomerOrderRepository : JpaRepository<TD_CustomerOrder, Long> {

    @EntityGraph(attributePaths = ["items"])
    fun findWithItemsById(id: Long): TD_CustomerOrder?

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
        "update TD_CustomerOrder o set o.status = :to, o.paymentRef = :paymentRef, o.updatedAt = :at " +
            "where o.id = :id and o.status = :from",
    )
    fun updateStatusIf(id: Long, from: String, to: String, paymentRef: String?, at: Instant): Int
}
