package com.domain.auth.me.resource;

import com.domain.auth.authManager.dtos.PermissionsOutputDto;
import com.domain.auth.permissions.Permissions;
import com.domain.auth.permissions.services.PermissionsService;
import com.domain.auth.roles.Roles;
import com.domain.auth.rolesPermissions.RolesPermissions;
import com.domain.auth.users.dtos.UserCompanyOutputDto;
import com.domain.auth.users.services.UserService;
import io.quarkus.security.Authenticated;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.jwt.JsonWebToken;

import java.util.List;
import java.util.Set;

@Path("/me")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class MeResource {
    @Inject
    JsonWebToken jwt;

    @Inject
    UserService userService;

    @Inject
    PermissionsService permissionsService;

    @GET
    @Path("/companies")
    @Authenticated
    public Response getUserCompanies() {
        Long userId = Long.valueOf(jwt.getSubject());
        List<UserCompanyOutputDto> companies = userService.getUserAllowedCompanies(userId);

        return Response.ok(companies).build();
    }

    @GET
    @Path("/permissions")
    @Authenticated
    public Response getPermissions() {
        Set<String> group = jwt.getGroups();
        if (group == null || group.isEmpty())
            return Response.ok().build();

        Roles role = Roles.getByName(group.iterator().next());
        List<Permissions> permissions = RolesPermissions.getPermissionByRole(role);
        List<PermissionsOutputDto> dto = permissionsService.getMethodsByPermissions(permissions);

        return Response.ok(dto).build();
    }
}