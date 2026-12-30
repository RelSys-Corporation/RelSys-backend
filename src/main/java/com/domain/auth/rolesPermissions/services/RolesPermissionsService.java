package com.domain.auth.rolesPermissions.services;

import com.domain.auth.permissions.Permissions;
import com.domain.auth.roles.Roles;
import com.domain.auth.rolesPermissions.RolesPermissions;
import com.domain.shared.SyncDiff;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.NotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class RolesPermissionsService {

    @Transactional
    public List<RolesPermissions> syncRolePermissions(
            Long roleId,
            List<Long> permissionIds
    ) {
        Roles role = Roles.getByIdOrThrow(roleId);

        List<RolesPermissions> existingLinks = RolesPermissions.getByRole(role);
        List<Long> existingPermissionIds = existingLinks.stream()
                .map(rp -> rp.permission.id)
                .toList();

        SyncDiff<Long> diff = SyncDiff.compute(existingPermissionIds, permissionIds, Message.Entity.PERMISSION);

        List<Permissions> permissionsToAdd = resolvePermissionsOrThrow(diff.toAdd());

        if (!diff.toRemove().isEmpty()) {
            RolesPermissions.deleteByRoleAndPermissionIds(role, diff.toRemove());
        }

        List<RolesPermissions> result = new ArrayList<>();
        for (RolesPermissions existing : existingLinks) {
            if (!diff.toRemove().contains(existing.permission.id)) {
                result.add(existing);
            }
        }

        for (Permissions permission : permissionsToAdd) {
            result.add(RolesPermissions.create(role, permission));
        }

        return result;
    }

    private List<Permissions> resolvePermissionsOrThrow(Set<Long> permissionIds) {
        if (permissionIds.isEmpty()) {
            return List.of();
        }

        List<Permissions> found = Permissions.list("id in ?1", permissionIds);
        if (found.size() != permissionIds.size()) {
            Set<Long> foundIds = found.stream().map(p -> p.id).collect(Collectors.toSet());
            Long missingId = permissionIds.stream()
                    .filter(id -> !foundIds.contains(id))
                    .findFirst()
                    .orElseThrow();
            throw new NotFoundException(Message.format(Message.Type.NOT_FOUND, Message.Entity.PERMISSION, missingId));
        }

        return found;
    }
}
