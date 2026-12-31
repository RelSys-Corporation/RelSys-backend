package com.domain.auth.users.usersCompany;

import com.domain.auth.users.Users;
import com.domain.shared.BaseEntity;
import com.domain.system.company.Company;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.*;

import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "USERS_COMPANY", schema = "AUTH")
public class UsersCompany extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "USER_ID", nullable = false)
    Users user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COMPANY_ID", nullable = false)
    Company company;

    protected UsersCompany() {}

    private UsersCompany(
            Users user,
            Company company
    ) {
        if (user == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.USER));

        if (company == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.COMPANY));

        this.user = user;
        this.company = company;
    }

    static public UsersCompany create(
            Users user,
            Company company
    ) {
        UsersCompany usersCompany = new UsersCompany(
                user,
                company
        );
        usersCompany.persist();

        return usersCompany;
    }

    public static List<Long> getCompanyIdsByUser(Users user) {
        if (user == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.USER));

        return UsersCompany.getEntityManager()
                .createQuery("""
                        SELECT uc.company.id
                          FROM UsersCompany uc
                         WHERE uc.user.id = :userId
                        """, Long.class)
                .setParameter("userId", user.id)
                .getResultList();
    }

    public static Long deleteByUserAndCompanyIds(Users user, Collection<Long> companyIds) {
        if (user == null || companyIds == null || companyIds.isEmpty())
            return 0L;

        return UsersCompany.delete("user.id = ?1 and company.id in ?2", user.id, companyIds);
    }

    public static Long createByUserAndCompanies(Users user, Collection<Company> companies) {
        if (user == null || companies == null || companies.isEmpty())
            return 0L;

        int counter = 0;
        for (Company company : companies) {
            counter += 1;
            UsersCompany.create(user, company);
        }

        return (long) counter;
    }


}
