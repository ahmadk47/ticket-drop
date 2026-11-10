package com.pdl.ticketdrop.dto.user

import com.pdl.ticketdrop.enums.UserRole

data class UserDto(
    val id: Long,
    val username: String,
    val passwordHash: String,
    val role: UserRole,
)
