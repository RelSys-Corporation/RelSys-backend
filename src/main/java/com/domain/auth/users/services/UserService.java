package com.domain.auth.users.services;

import com.domain.auth.users.Users;
import com.domain.auth.users.dtos.UserCompanyOutputDto;
import com.domain.auth.users.usersCompany.UsersCompany;
import com.domain.system.company.Company;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class UserService {
    public List<UserCompanyOutputDto> getUserAllowedCompanies(Long userId) {
        List<UserCompanyOutputDto> companies = new ArrayList<>();

        for (Company company : UsersCompany.<Company>list("""
                SELECT uc.company
                  FROM UsersCompany uc
                 WHERE uc.user.id = ?1""", userId)) {
            companies.add(UserCompanyOutputDto.from(company));
        }

        return companies;
    }

    public void updateUsersCompanies(
            Long userId,
            List<Long> companiesId
    ) {
        Users user = Users.getByIdOrThrow(userId);

        for (Long companyId : companiesId)
            UsersCompany.create(user, Company.getByIdOrThrow(companyId));
    }
}
