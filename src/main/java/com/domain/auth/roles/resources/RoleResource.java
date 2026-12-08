package com.domain.auth.roles.resources;

import com.domain.auth.permissions.Authorities;
import com.domain.auth.roles.Roles;
import com.domain.auth.roles.dtos.RoleInputDto;
import com.domain.auth.roles.dtos.RoleOutputDto;
import com.domain.auth.roles.mappers.RoleDtoMapper;
import com.domain.auth.rolesPermissions.RolesPermissions;
import com.domain.auth.rolesPermissions.dtos.PermissionsInputDto;
import com.domain.auth.rolesPermissions.dtos.RolesPermissionsOutputDto;
import com.domain.auth.rolesPermissions.mappers.RolesPermissionsDtoMapper;
import com.domain.auth.rolesPermissions.services.RolesPermissionsService;
import com.domain.system.message.Message;
import com.infrastructure.annotations.RequiredField;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.net.URI;
import java.util.List;

@Path("/role")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class RoleResource {
    @Inject
    RolesPermissionsService rolesPermissionsService;

    @POST
    @Transactional
    @RolesAllowed(Authorities.POST_ROLE)
    public Response createRole(@Valid RoleInputDto dto) {
        Roles role = Roles.create(dto.name());

        RoleOutputDto roleOutputDto = RoleDtoMapper.toDto(role);

        URI uri = URI.create("/role/" + roleOutputDto.id());

        return Response.created(uri)
                .entity(roleOutputDto)
                .build();
    }

    @POST
    @Transactional
    @Path("/{id}/permissions")
    @RolesAllowed(Authorities.PUT_ROLE_PERMISSION)
    public Response givePermissionsToRole(
            @PathParam("id")
            @RequiredField(entity = Message.Entity.ROLE)
            Long roleId,
            @RequiredField(entity = Message.Entity.PERMISSION)
            List<@Valid PermissionsInputDto> permissionsDto
    ) {
        List<RolesPermissions> rolesPermissions = rolesPermissionsService.givePermissionsToRole(
                roleId,
                permissionsDto
        );

        List<RolesPermissionsOutputDto> rolesPermissionsOutputDto = RolesPermissionsDtoMapper.toDto(rolesPermissions);

        URI uri = URI.create("/role/" + roleId + "/permissions");

        return Response.created(uri)
                .entity(rolesPermissionsOutputDto)
                .build();
    }

    @GET
    @Path("/all")
    @RolesAllowed(Authorities.GET_ROLE)
    public Response getAllRoles() {
        List<RoleOutputDto> roles = Roles.<Roles>findAll()
                .list()
                .stream()
                .map(RoleDtoMapper::toDto)
                .toList();

        return Response.ok(roles).build();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed(Authorities.GET_ID_ROLE)
    public Response getRoleById(@PathParam("id") Long id) {
        Roles role = Roles.getByIdOrThrow(id);

        RoleOutputDto dto = RoleDtoMapper.toDto(role);

        return Response.ok(dto).build();
    }
}
