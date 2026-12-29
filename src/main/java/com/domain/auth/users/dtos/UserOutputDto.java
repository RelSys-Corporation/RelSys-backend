package com.domain.auth.users.dtos;

import com.domain.auth.users.Users;

public record UserOutputDto(
        Long id,
        String name
) {
    public static UserOutputDto from(Users user) {
        return new UserOutputDto(user.id, user.name);
    }
}
