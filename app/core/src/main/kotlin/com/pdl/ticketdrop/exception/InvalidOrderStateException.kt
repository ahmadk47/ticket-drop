package com.pdl.ticketdrop.exception

import com.pdl.ticketdrop.enums.OrderStatus

class InvalidOrderStateException(val orderId: Long, val status: OrderStatus) :
    TicketDropException("Order $orderId is $status")
