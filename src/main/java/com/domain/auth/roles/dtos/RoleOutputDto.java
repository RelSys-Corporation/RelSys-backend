package com.domain.auth.roles.dtos;

import com.domain.auth.roles.Roles;

public record RoleOutputDto(
        Long id,
        String name
) {
    public static RoleOutputDto from(Roles role) {
        return new RoleOutputDto(
                role.id,
                role.name
        );
    }
}
