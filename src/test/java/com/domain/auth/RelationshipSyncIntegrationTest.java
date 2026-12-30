package com.domain.auth;

import com.domain.auth.permissions.Permissions;
import com.domain.auth.roles.Roles;
import com.domain.auth.users.Users;
import com.domain.system.company.Company;
import com.testsupport.AbstractIntegrationTest;
import com.testsupport.AuthTestHelper;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class RelationshipSyncIntegrationTest extends AbstractIntegrationTest {

    @Inject
    EntityManager em;

    @Test
    void shouldSyncUserCompaniesAddingRemovingAndPreservingExistingLinks() {
        Company companyA = seeder.createCompany("Sync Comp A", "A", true);
        Company companyB = seeder.createCompany("Sync Comp B", "B", false);
        Company companyC = seeder.createCompany("Sync Comp C", "C", false);
        Roles admin = seeder.getAdminRole();
        seeder.createUser("sync-admin", "Admin@123", admin, companyA);
        Users target = seeder.createUser("sync-target", "Target@123", admin, companyA, companyB);

        String adminToken = AuthTestHelper.loginAndGetBearerCookie("sync-admin", "Admin@123", companyA.id);
        Map<Long, Long> initialLinks = fetchUserCompanyRowIds(target.id);
        assertEquals(2, initialLinks.size());
        Long keptRowId = initialLinks.get(companyB.id);
        assertNotNull(keptRowId);

        // Sync from [A, B] -> [B, C]: remove A, keep B (same PK), add C
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + companyB.id + "," + companyC.id + "]")
                .when()
                .put("/user/" + target.id + "/companies")
                .then()
                .statusCode(200);

        Map<Long, Long> afterFirstSync = fetchUserCompanyRowIds(target.id);
        assertEquals(2, afterFirstSync.size());
        assertFalse(afterFirstSync.containsKey(companyA.id));
        assertTrue(afterFirstSync.containsKey(companyB.id));
        assertTrue(afterFirstSync.containsKey(companyC.id));
        assertEquals(keptRowId, afterFirstSync.get(companyB.id), "Kept link must not be recreated");

        // Idempotent call with duplicates: [B, B, C, C]
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + companyB.id + "," + companyB.id + "," + companyC.id + "," + companyC.id + "]")
                .when()
                .put("/user/" + target.id + "/companies")
                .then()
                .statusCode(200);

        Map<Long, Long> afterDuplicateSync = fetchUserCompanyRowIds(target.id);
        assertEquals(afterFirstSync, afterDuplicateSync, "Idempotent sync must preserve all row IDs");

        // Empty list clears all links
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[]")
                .when()
                .put("/user/" + target.id + "/companies")
                .then()
                .statusCode(200);

        assertTrue(fetchUserCompanyRowIds(target.id).isEmpty());
    }

    @Test
    void shouldRejectInvalidInputsOnUserCompaniesSyncWithoutMutatingState() {
        Company companyA = seeder.createCompany("Err Comp A", "A", true);
        Roles admin = seeder.getAdminRole();
        seeder.createUser("err-admin", "Admin@123", admin, companyA);
        Users target = seeder.createUser("err-target", "Target@123", admin, companyA);

        String adminToken = AuthTestHelper.loginAndGetBearerCookie("err-admin", "Admin@123", companyA.id);
        Map<Long, Long> initialLinks = fetchUserCompanyRowIds(target.id);

        // Non-existent company ID -> 404 and rollback
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + companyA.id + ", 999999]")
                .when()
                .put("/user/" + target.id + "/companies")
                .then()
                .statusCode(404);
        assertEquals(initialLinks, fetchUserCompanyRowIds(target.id));

        // Null element inside list -> 400 and rollback
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + companyA.id + ", null]")
                .when()
                .put("/user/" + target.id + "/companies")
                .then()
                .statusCode(400);
        assertEquals(initialLinks, fetchUserCompanyRowIds(target.id));

        // Null body -> 400
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("null")
                .when()
                .put("/user/" + target.id + "/companies")
                .then()
                .statusCode(400);
        assertEquals(initialLinks, fetchUserCompanyRowIds(target.id));

        // Non-existent user ID -> 404
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + companyA.id + "]")
                .when()
                .put("/user/999999/companies")
                .then()
                .statusCode(404);
    }

    @Test
    void shouldSyncRolePermissionsAddingRemovingAndPreservingExistingLinks() {
        Company company = seeder.createCompany("Role Sync Comp", "RSC", true);
        Roles admin = seeder.getAdminRole();
        seeder.createUser("role-sync-admin", "Admin@123", admin, company);

        List<Permissions> permissions = Permissions.<Permissions>findAll().list();
        assertTrue(permissions.size() >= 3, "Expected at least 3 seeded permissions");
        Long p1 = permissions.get(0).id;
        Long p2 = permissions.get(1).id;
        Long p3 = permissions.get(2).id;

        String adminToken = AuthTestHelper.loginAndGetBearerCookie("role-sync-admin", "Admin@123", company.id);

        Long roleId = given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of("name", "CUSTOM_SYNC_ROLE"))
                .when()
                .post("/role")
                .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");

        // Initial assignment [p1, p2]
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + p1 + "," + p2 + "]")
                .when()
                .put("/role/" + roleId + "/permissions")
                .then()
                .statusCode(200)
                .body("size()", equalTo(2))
                .body("id", containsInAnyOrder(p1.intValue(), p2.intValue()));

        Map<Long, Long> initialLinks = fetchRolePermissionRowIds(roleId);
        Long keptRowId = initialLinks.get(p2);
        assertNotNull(keptRowId);

        // Sync from [p1, p2] -> [p2, p3]: remove p1, keep p2 (same PK), add p3
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + p2 + "," + p3 + "]")
                .when()
                .put("/role/" + roleId + "/permissions")
                .then()
                .statusCode(200)
                .body("size()", equalTo(2))
                .body("id", containsInAnyOrder(p2.intValue(), p3.intValue()));

        Map<Long, Long> afterSync = fetchRolePermissionRowIds(roleId);
        assertEquals(2, afterSync.size());
        assertFalse(afterSync.containsKey(p1));
        assertTrue(afterSync.containsKey(p2));
        assertTrue(afterSync.containsKey(p3));
        assertEquals(keptRowId, afterSync.get(p2), "Kept role-permission link must not be recreated");

        // Idempotent call with duplicates: [p2, p2, p3]
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + p2 + "," + p2 + "," + p3 + "]")
                .when()
                .put("/role/" + roleId + "/permissions")
                .then()
                .statusCode(200)
                .body("size()", equalTo(2))
                .body("id", containsInAnyOrder(p2.intValue(), p3.intValue()));

        assertEquals(afterSync, fetchRolePermissionRowIds(roleId));

        // Empty list removes all permissions
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[]")
                .when()
                .put("/role/" + roleId + "/permissions")
                .then()
                .statusCode(200)
                .body("size()", equalTo(0));

        assertTrue(fetchRolePermissionRowIds(roleId).isEmpty());
    }

    @Test
    void shouldRejectInvalidInputsOnRolePermissionsSyncWithoutMutatingState() {
        Company company = seeder.createCompany("Role Err Comp", "REC", true);
        Roles admin = seeder.getAdminRole();
        seeder.createUser("role-err-admin", "Admin@123", admin, company);

        List<Permissions> permissions = Permissions.<Permissions>findAll().list();
        Long p1 = permissions.get(0).id;

        String adminToken = AuthTestHelper.loginAndGetBearerCookie("role-err-admin", "Admin@123", company.id);

        Long roleId = given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of("name", "CUSTOM_ERR_ROLE"))
                .when()
                .post("/role")
                .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");

        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + p1 + "]")
                .when()
                .put("/role/" + roleId + "/permissions")
                .then()
                .statusCode(200);

        Map<Long, Long> initialLinks = fetchRolePermissionRowIds(roleId);

        // Non-existent permission ID -> 404 and rollback
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + p1 + ", 999999]")
                .when()
                .put("/role/" + roleId + "/permissions")
                .then()
                .statusCode(404);
        assertEquals(initialLinks, fetchRolePermissionRowIds(roleId));

        // Null element inside list -> 400 and rollback
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + p1 + ", null]")
                .when()
                .put("/role/" + roleId + "/permissions")
                .then()
                .statusCode(400);
        assertEquals(initialLinks, fetchRolePermissionRowIds(roleId));

        // Null body -> 400
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("null")
                .when()
                .put("/role/" + roleId + "/permissions")
                .then()
                .statusCode(400);
        assertEquals(initialLinks, fetchRolePermissionRowIds(roleId));

        // Non-existent role ID -> 404
        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + p1 + "]")
                .when()
                .put("/role/999999/permissions")
                .then()
                .statusCode(404);
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Long> fetchUserCompanyRowIds(Long userId) {
        List<Object[]> rows = em.createNativeQuery("""
                        SELECT COMPANY_ID, ID
                          FROM AUTH.USERS_COMPANY
                         WHERE USER_ID = :userId
                        """)
                .setParameter("userId", userId)
                .getResultList();
        return rows.stream().collect(Collectors.toMap(
                row -> ((Number) row[0]).longValue(),
                row -> ((Number) row[1]).longValue()
        ));
    }

    @SuppressWarnings("unchecked")
    private Map<Long, Long> fetchRolePermissionRowIds(Long roleId) {
        List<Object[]> rows = em.createNativeQuery("""
                        SELECT PERMISSION_ID, ID
                          FROM AUTH.ROLES_PERMISSIONS
                         WHERE ROLE_ID = :roleId
                        """)
                .setParameter("roleId", roleId)
                .getResultList();
        return rows.stream().collect(Collectors.toMap(
                row -> ((Number) row[0]).longValue(),
                row -> ((Number) row[1]).longValue()
        ));
    }
}
