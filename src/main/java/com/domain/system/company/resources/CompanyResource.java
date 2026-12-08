package com.domain.system.company.resources;

import com.domain.auth.permissions.Authorities;
import com.domain.system.company.Company;
import com.domain.system.company.dtos.CompanyInputDto;
import com.domain.system.company.dtos.CompanyOutputDto;
import com.domain.system.company.mappers.CompanyDtoMapper;
import com.domain.system.company.services.CompanyService;
import com.domain.system.message.Message;
import com.infrastructure.annotations.RequiredField;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.net.URI;

@Path("/company")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class CompanyResource {
    @Inject
    CompanyService companyService;

    @POST
    @Transactional
    @RolesAllowed(Authorities.POST_COMPANY)
    public Response createCompany(
            @RequiredField(entity = Message.Entity.COMPANY, property = Message.Property.DATA)
            @Valid
            CompanyInputDto dto
    ) {
        Company company = companyService.createCompany(
                dto.corporateName(),
                dto.tradeName(),
                dto.isHeadquarter(),
                dto.companyId()
        );

        CompanyOutputDto companyOutputDto = CompanyDtoMapper.toDto(company);

        URI uri = URI.create("/company/" + companyOutputDto.id());

        return Response.created(uri)
                .entity(companyOutputDto)
                .build();
    }
}
