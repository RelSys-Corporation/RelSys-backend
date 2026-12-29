package com.testsupport;

import com.domain.auth.permissions.Authorities;
import com.domain.auth.permissions.Permissions;
import com.domain.auth.roles.Roles;
import com.domain.auth.rolesPermissions.RolesPermissions;
import com.domain.auth.users.Users;
import com.domain.auth.users.usersCompany.UsersCompany;
import com.domain.system.company.Company;
import com.infrastructure.security.utils.HashUtils;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;

import java.util.List;

/**
 * Seeds and resets test fixtures inside PostgreSQL while preserving Flyway V1 catalog seeds.
 */
@ApplicationScoped
public class TestDataSeeder {

    @Inject
    EntityManager em;

    @Transactional
    public void cleanTransactionalData() {
        em.createNativeQuery("""
                TRUNCATE TABLE
                    FINANCIAL.CASH_MOVEMENT,
                    FINANCIAL.CASH_PROCESS_ITEM,
                    FINANCIAL.CASH_PROCESS,
                    FINANCIAL.FINANCIAL_TITLE,
                    FINANCIAL.FINANCIAL_TITLE_BATCH,
                    ACCOUNTING.LEDGER_ACCOUNT,
                    FINANCIAL.PAYMENT_METHOD,
                    FINANCIAL.TREASURY_ACCOUNT,
                    STOCK.PRODUCT_SALE_BATCH,
                    STOCK.STOCK_MOVEMENT,
                    COMMERCIAL.PRODUCT_SALE,
                    COMMERCIAL.SALE,
                    COMMERCIAL.PRODUCT_BATCH,
                    COMMERCIAL.PRODUCT_SUPPLIER,
                    COMMERCIAL.PRODUCT,
                    STOCK.WAREHOUSE_LOCATION,
                    STOCK.WAREHOUSE,
                    CRM.CLIENT,
                    CRM.SUPPLIER,
                    CRM.PHYSICAL_PERSON,
                    CRM.LEGAL_PERSON,
                    CRM.PERSON,
                    SYSTEM.DOCUMENT_ORIGIN,
                    AUTH.USERS_COMPANY,
                    AUTH.USERS,
                    SYSTEM.COMPANY
                RESTART IDENTITY CASCADE
                """).executeUpdate();

        em.createNativeQuery("""
                DELETE FROM AUTH.ROLES_PERMISSIONS rp
                 USING AUTH.ROLES r
                 WHERE rp.ROLE_ID = r.ID
                   AND r.NAME <> 'ADMIN'
                """).executeUpdate();

        em.createNativeQuery("DELETE FROM AUTH.ROLES WHERE NAME <> 'ADMIN'").executeUpdate();
        em.flush();
        em.clear();
    }

    @Transactional
    public Company createCompany(String corporateName, String tradeName, boolean isHeadquarter) {
        return Company.create(corporateName, tradeName, isHeadquarter, null);
    }

    @Transactional
    public Roles getAdminRole() {
        return Roles.getByName("ADMIN");
    }

    @Transactional
    public Roles createRoleWithAuthorities(String roleName, List<String> authorities) {
        Roles role = Roles.create(roleName);
        for (String authority : authorities) {
            String[] parts = authority.split("-", 2);
            Permissions permission = Permissions.find(
                    "methodName = ?1 and entity.name = ?2",
                    parts[0],
                    parts[1]
            ).firstResult();
            if (permission == null) {
                throw new IllegalStateException("Permission not found in V1 seed: " + authority);
            }
            RolesPermissions.create(role, permission);
        }
        return role;
    }

    @Transactional
    public Users createUser(String username, String rawPassword, Roles role, Company... allowedCompanies) {
        Users user = Users.create(username, HashUtils.encode(rawPassword), role);
        for (Company company : allowedCompanies) {
            UsersCompany.create(user, company);
        }
        return user;
    }

    @Transactional
    public Long insertSupplier(Long companyId, String name, String email) {
        Long personId = ((Number) em.createNativeQuery("""
                        INSERT INTO CRM.PERSON (COMPANY_ID, NAME, EMAIL, PERSON_TYPE_ACRONYM)
                        VALUES (:companyId, :name, :email, 'D')
                        RETURNING ID
                        """)
                .setParameter("companyId", companyId)
                .setParameter("name", name)
                .setParameter("email", email)
                .getSingleResult()).longValue();

        return ((Number) em.createNativeQuery("""
                        INSERT INTO CRM.SUPPLIER (COMPANY_ID, PERSON_ID, PERSON_STATUS_ID)
                        VALUES (:companyId, :personId, 1)
                        RETURNING ID
                        """)
                .setParameter("companyId", companyId)
                .setParameter("personId", personId)
                .getSingleResult()).longValue();
    }

    @Transactional
    public Long insertClient(Long companyId, String name, String email) {
        Long personId = ((Number) em.createNativeQuery("""
                        INSERT INTO CRM.PERSON (COMPANY_ID, NAME, EMAIL, PERSON_TYPE_ACRONYM)
                        VALUES (:companyId, :name, :email, 'D')
                        RETURNING ID
                        """)
                .setParameter("companyId", companyId)
                .setParameter("name", name)
                .setParameter("email", email)
                .getSingleResult()).longValue();

        return ((Number) em.createNativeQuery("""
                        INSERT INTO CRM.CLIENT (COMPANY_ID, PERSON_ID, PERSON_STATUS_ID)
                        VALUES (:companyId, :personId, 1)
                        RETURNING ID
                        """)
                .setParameter("companyId", companyId)
                .setParameter("personId", personId)
                .getSingleResult()).longValue();
    }

    @Transactional
    public Long insertTreasuryAccount(Long companyId, String name) {
        return insertTreasuryAccount(companyId, name, true);
    }

    @Transactional
    public Long insertTreasuryAccount(Long companyId, String name, boolean active) {
        return ((Number) em.createNativeQuery("""
                        INSERT INTO FINANCIAL.TREASURY_ACCOUNT (COMPANY_ID, NAME, ACTIVE)
                        VALUES (:companyId, :name, :active)
                        RETURNING ID
                        """)
                .setParameter("companyId", companyId)
                .setParameter("name", name)
                .setParameter("active", active)
                .getSingleResult()).longValue();
    }

    @Transactional
    public Long insertPaymentMethod(Long companyId, String name, String acronym) {
        return insertPaymentMethod(companyId, name, acronym, "SINGLE", null);
    }

    @Transactional
    public Long insertPaymentMethod(Long companyId, String name, String acronym, Long treasuryAccountId) {
        return insertPaymentMethod(companyId, name, acronym, "SINGLE", treasuryAccountId);
    }

    @Transactional
    public Long insertPaymentMethod(Long companyId, String name, String acronym, String paymentMethodTypeName, Long treasuryAccountId) {
        if (treasuryAccountId == null) {
            return ((Number) em.createNativeQuery("""
                            INSERT INTO FINANCIAL.PAYMENT_METHOD (COMPANY_ID, NAME, ACRONYM, PAYMENT_METHOD_TYPE_ID)
                            SELECT :companyId, :name, :acronym, pmt.ID
                              FROM FINANCIAL.PAYMENT_METHOD_TYPE pmt
                             WHERE pmt.NAME = :typeName
                            RETURNING ID
                            """)
                    .setParameter("companyId", companyId)
                    .setParameter("name", name)
                    .setParameter("acronym", acronym)
                    .setParameter("typeName", paymentMethodTypeName)
                    .getSingleResult()).longValue();
        }

        return ((Number) em.createNativeQuery("""
                        INSERT INTO FINANCIAL.PAYMENT_METHOD (COMPANY_ID, NAME, ACRONYM, PAYMENT_METHOD_TYPE_ID, TREASURY_ACCOUNT_ID)
                        SELECT :companyId, :name, :acronym, pmt.ID, :treasuryAccountId
                          FROM FINANCIAL.PAYMENT_METHOD_TYPE pmt
                         WHERE pmt.NAME = :typeName
                        RETURNING ID
                        """)
                .setParameter("companyId", companyId)
                .setParameter("name", name)
                .setParameter("acronym", acronym)
                .setParameter("typeName", paymentMethodTypeName)
                .setParameter("treasuryAccountId", treasuryAccountId)
                .getSingleResult()).longValue();
    }

    @Transactional
    public Long insertLedgerAccount(Long companyId, String name, String fluxAcronym) {
        return ((Number) em.createNativeQuery("""
                        INSERT INTO ACCOUNTING.LEDGER_ACCOUNT (COMPANY_ID, NAME, FLUX_ACRONYM)
                        VALUES (:companyId, :name, :fluxAcronym)
                        RETURNING ID
                        """)
                .setParameter("companyId", companyId)
                .setParameter("name", name)
                .setParameter("fluxAcronym", fluxAcronym)
                .getSingleResult()).longValue();
    }

    @Transactional
    public Long insertDocumentOrigin(Long companyId, String policyCode) {
        return ((Number) em.createNativeQuery("""
                        INSERT INTO SYSTEM.DOCUMENT_ORIGIN (COMPANY_ID, ORIGIN_POLICY_ID)
                        SELECT :companyId, op.ID
                          FROM SYSTEM.ORIGIN_POLICY op
                         WHERE op.CODE = :policyCode
                        RETURNING ID
                        """)
                .setParameter("companyId", companyId)
                .setParameter("policyCode", policyCode)
                .getSingleResult()).longValue();
    }

    public static String adminAuthorityExample() {
        return Authorities.POST_PRODUCT;
    }
}
