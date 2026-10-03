package com.pdl.ticketdrop.dao.hibernate.order

import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dao.hibernate.repository.CustomerOrderRepository
import com.pdl.ticketdrop.dto.order.NewOrderDto
import com.pdl.ticketdrop.dto.order.OrderDto
import org.springframework.stereotype.Component
import java.time.Instant

@Component
class OrderHibernateDao(
    private val customerOrderRepository: CustomerOrderRepository,
    private val orderEntityMapper: OrderEntityMapper,
) : OrderDao {

    override fun create(order: NewOrderDto, createdAt: Instant): Long =
        customerOrderRepository.save(orderEntityMapper.toEntity(order, createdAt)).id!!

    override fun findById(id: Long): OrderDto? =
        customerOrderRepository.findWithItemsById(id)?.let(orderEntityMapper::toDto)
}
