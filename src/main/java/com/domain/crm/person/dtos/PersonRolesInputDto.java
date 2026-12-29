package com.domain.crm.person.dtos;

public record PersonRolesInputDto(
        Boolean client,
        Boolean supplier
) {
}
