package com.domain.auth.rolesPermissions;

import com.domain.auth.permissions.Permissions;
import com.domain.auth.roles.Roles;
import com.domain.shared.BaseEntity;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.*;

import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "ROLES_PERMISSIONS", schema = "AUTH")
public class RolesPermissions extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ROLE_ID", nullable = false)
    public Roles role;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PERMISSION_ID", nullable = false)
    public Permissions permission;

    protected RolesPermissions() {}

    private RolesPermissions(
            Roles role,
            Permissions permission
    ) {
        if (role == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.ROLE));

        if (permission == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PERMISSION));

        this.role = role;
        this.permission = permission;
    }

    public static RolesPermissions create(
            Roles role,
            Permissions permission
    ) {
        RolesPermissions rolesPermissions = new RolesPermissions(
                role,
                permission
        );
        rolesPermissions.persist();

        return rolesPermissions;
    }

    public static List<Permissions> getPermissionByRole(Roles role) {
        if (role == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.ROLE));

        return Permissions.<Permissions>find(
                        """
                        select rp.permission
                          from RolesPermissions rp
                         where rp.role.id = ?1
                        """,
                role.id
        ).list();
    }

    public static List<RolesPermissions> getByRole(Roles role) {
        if (role == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.ROLE));

        return RolesPermissions.list("role.id = ?1", role.id);
    }

    public static long deleteByRoleAndPermissionIds(Roles role, Collection<Long> permissionIds) {
        if (role == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.ROLE));

        if (permissionIds == null || permissionIds.isEmpty())
            return 0;

        return RolesPermissions.delete("role.id = ?1 and permission.id in ?2", role.id, permissionIds);
    }
}
