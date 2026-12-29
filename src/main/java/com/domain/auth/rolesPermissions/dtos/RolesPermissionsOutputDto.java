package com.domain.auth.rolesPermissions.dtos;

import com.domain.auth.rolesPermissions.RolesPermissions;

import java.util.List;

public record RolesPermissionsOutputDto(
        Long id
) {
    public static RolesPermissionsOutputDto from(RolesPermissions rolePermission) {
        return new RolesPermissionsOutputDto(rolePermission.permission.id);
    }

    public static List<RolesPermissionsOutputDto> fromList(List<RolesPermissions> permissions) {
        return permissions.stream()
                .map(RolesPermissionsOutputDto::from)
                .toList();
    }
}
