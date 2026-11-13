package com.pdl.ticketdrop.dao.hibernate.order

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dao.hibernate.repository.CustomerOrderRepository
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.entities.TD_CustomerOrder
import com.pdl.ticketdrop.enums.OrderStatus
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class OrderHibernateDao(
    private val customerOrderRepository: CustomerOrderRepository,
    private val orderEntityMapper: OrderEntityMapper,
) : OrderDao {

    override fun create(order: NewOrderDto, createdAt: Instant): Long {
        val saved: TD_CustomerOrder = customerOrderRepository.save(orderEntityMapper.toEntity(order, createdAt))
        return saved.id!!
    }

    override fun findById(id: Long): OrderDto? {
        val entity: TD_CustomerOrder? = customerOrderRepository.findWithItemsById(id)
        if (entity == null) {
            return null
        }
        return orderEntityMapper.toDto(entity)
    }

    override fun updateStatus(orderId: Long, from: OrderStatus, to: OrderStatus, paymentRef: String?, at: Instant): Boolean {
        val updatedRows: Int = customerOrderRepository.updateStatusIf(orderId, from.name, to.name, paymentRef, at)
        return updatedRows == 1
    }
}
