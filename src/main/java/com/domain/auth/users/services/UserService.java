package com.domain.auth.users.services;

import com.domain.auth.users.Users;
import com.domain.auth.users.dtos.UserCompanyOutputDto;
import com.domain.auth.users.usersCompany.UsersCompany;
import com.domain.shared.SyncDiff;
import com.domain.system.company.Company;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.NotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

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
        SyncDiff<Long> diff = SyncDiff.compute(existingCompanyIds, companiesId, Message.Entity.COMPANY);

        List<Company> companiesToAdd = resolveCompaniesOrThrow(diff.toAdd());

        if (!diff.toRemove().isEmpty()) {
            UsersCompany.deleteByUserAndCompanyIds(user, diff.toRemove());
        }

        for (Company company : companiesToAdd) {
            UsersCompany.create(user, company);
        }
    }

    private List<Company> resolveCompaniesOrThrow(Set<Long> companyIds) {
        if (companyIds.isEmpty()) {
            return List.of();
        }

        List<Company> found = Company.list("id in ?1", companyIds);
        if (found.size() != companyIds.size()) {
            Set<Long> foundIds = found.stream().map(c -> c.id).collect(Collectors.toSet());
            Long missingId = companyIds.stream()
                    .filter(id -> !foundIds.contains(id))
                    .findFirst()
                    .orElseThrow();
            throw new NotFoundException(Message.format(Message.Type.NOT_FOUND, Message.Entity.COMPANY, missingId));
        }

        return found;
    }
}
