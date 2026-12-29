package com.domain.system.company.dtos;

import com.domain.system.company.Company;

public record CompanyOutputDto(
        Long id
) {
    public static CompanyOutputDto from(Company entity) {
        return new CompanyOutputDto(entity.id);
    }
}
