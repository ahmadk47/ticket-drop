package com.pdl.ticketdrop.dao.hibernate.user

import com.pdl.ticketdrop.dto.user.UserDto
import com.pdl.ticketdrop.entities.AppUserEntity
import com.pdl.ticketdrop.enums.UserRole
import org.springframework.stereotype.Component

@Component
class UserEntityMapper {

    fun toDto(entity: AppUserEntity) = UserDto(
        id = entity.id!!,
        username = entity.username,
        passwordHash = entity.passwordHash,
        role = UserRole.valueOf(entity.role),
    )
}
