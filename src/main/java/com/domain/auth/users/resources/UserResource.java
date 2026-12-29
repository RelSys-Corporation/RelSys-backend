package com.domain.auth.users.resources;

import com.domain.auth.authManager.dtos.RegisterInputDto;
import com.domain.auth.authManager.services.AuthService;
import com.domain.auth.permissions.Authorities;
import com.domain.auth.users.Users;
import com.domain.auth.users.dtos.UserOutputDto;
import com.domain.auth.users.services.UserService;
import com.domain.system.message.Message;
import com.infrastructure.annotations.RequiredField;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.net.URI;
import java.util.List;

@Path("/user")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class UserResource {
    @Inject
    AuthService authService;

    @Inject
    UserService userService;

    @GET
    @Path("/all")
    @RolesAllowed(Authorities.GET_USER)
    public Response getAllUsers() {
        List<UserOutputDto> users = Users.<Users>findAll()
                .stream()
                .map(UserOutputDto::from)
                .toList();

        return Response.ok(users).build();
    }

    @POST
    @Path("/first")
    @Transactional
    @PermitAll
    public Response createFirstUser(RegisterInputDto dto) {
        Users user = authService.createFirstUser(dto.userName(), dto.userPassword(), dto.roleId());

        URI uri = URI.create("/user/" + user.id);

        return Response.created(uri).build();
    }

    @PUT
    @Path("/{id}/companies")
    @Transactional
    @RolesAllowed(Authorities.PUT_USER_COMPANIES)
    public Response updateUserCompanies(
            @PathParam("id") Long userId,
            @RequiredField(entity = Message.Entity.COMPANY)
            List<Long> companiesId
    ) {
        userService.updateUsersCompanies(userId, companiesId);
        return Response.ok().build();
    }
}
