package com.domain.auth.me.resource;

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

@Path("/me")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class MeResource {
    @Inject
    JsonWebToken jwt;

    @Inject
    UserService userService;

    @GET
    @Path("/companies")
    @Authenticated
    public Response getUserCompanies() {
        Long userId = Long.valueOf(jwt.getSubject());
        List<UserCompanyOutputDto> companies = userService.getUserAllowedCompanies(userId);

        return Response.ok(companies).build();
    }
}