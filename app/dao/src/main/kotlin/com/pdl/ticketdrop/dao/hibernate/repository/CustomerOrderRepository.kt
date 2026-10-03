package com.pdl.ticketdrop.dao.hibernate.repository

import com.pdl.ticketdrop.entities.CustomerOrderEntity
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface CustomerOrderRepository : JpaRepository<CustomerOrderEntity, Long> {

    @EntityGraph(attributePaths = ["items"])
    fun findWithItemsById(id: Long): CustomerOrderEntity?
}
