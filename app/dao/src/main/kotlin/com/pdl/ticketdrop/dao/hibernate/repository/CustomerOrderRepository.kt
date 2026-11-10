package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.TD_CustomerOrder
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface CustomerOrderRepository : JpaRepository<TD_CustomerOrder, Long> {

    @EntityGraph(attributePaths = ["items"])
    fun findWithItemsById(id: Long): TD_CustomerOrder?
}
