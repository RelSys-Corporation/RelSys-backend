package com.domain.auth.users.services;

import com.domain.auth.users.Users;
import com.domain.auth.users.dtos.UserCompanyOutputDto;
import com.domain.auth.users.usersCompany.UsersCompany;
import com.domain.shared.SyncDiff;
import com.domain.system.company.Company;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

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

    @Transactional
    public void updateUsersCompanies(
            Long userId,
            List<Long> companiesId
    ) {
        Users user = Users.getByIdOrThrow(userId);

        List<Long> existingCompanyIds = UsersCompany.getCompanyIdsByUser(user);
        SyncDiff<Long> diff = SyncDiff.compute(existingCompanyIds, companiesId);

        List<Company> companiesToAdd = Company.getByIdsOrThrow(List.copyOf(diff.toAdd()));

        if (!diff.toRemove().isEmpty())
            UsersCompany.deleteByUserAndCompanyIds(user, diff.toRemove());

        if (!diff.toAdd().isEmpty())
            UsersCompany.createByUserAndCompanies(user, companiesToAdd);
    }
}
