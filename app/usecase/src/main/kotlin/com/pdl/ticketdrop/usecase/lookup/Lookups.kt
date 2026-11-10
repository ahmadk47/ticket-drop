package com.pdl.ticketdrop.usecase.lookup

import com.pdl.ticketdrop.dao.EventDao
import com.pdl.ticketdrop.dao.OrderDao
import com.pdl.ticketdrop.dto.event.EventDto
import com.pdl.ticketdrop.dto.order.OrderDto
import com.pdl.ticketdrop.exception.NotFoundException

fun EventDao.requireEvent(eventId: Long): EventDto =
    findById(eventId) ?: throw NotFoundException("Event $eventId not found")

fun OrderDao.requireOrder(orderId: Long): OrderDto =
    findById(orderId) ?: throw NotFoundException("Order $orderId not found")

/** Someone else's order looks exactly like a missing one, so order ids can't be probed. */
fun OrderDao.requireOwnedOrder(orderId: Long, requesterRef: String): OrderDto =
    findById(orderId)?.takeIf { it.customerRef == requesterRef } ?: throw NotFoundException("Order $orderId not found")
