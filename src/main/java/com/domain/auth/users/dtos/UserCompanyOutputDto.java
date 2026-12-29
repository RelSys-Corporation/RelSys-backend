package com.domain.auth.users.dtos;

import com.domain.system.company.Company;

public record UserCompanyOutputDto(
        Long companyId,
        String companyName
) {
    public static UserCompanyOutputDto from(Company company) {
        return new UserCompanyOutputDto(company.id, company.corporateName);
    }
}
