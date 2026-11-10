package com.pdl.ticketdrop.fakedao.user

import com.pdl.ticketdrop.dao.UserDao
import com.pdl.ticketdrop.dto.user.UserDto

class FakeUserDao(vararg users: UserDto) : UserDao {
    private val users = users.associateBy { it.username }

    override fun findByUsername(username: String): UserDto? = users[username]
}
