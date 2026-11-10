package com.pdl.ticketdrop.dao

import com.pdl.ticketdrop.dto.user.UserDto

interface UserDao {
    fun findByUsername(username: String): UserDto?
}
