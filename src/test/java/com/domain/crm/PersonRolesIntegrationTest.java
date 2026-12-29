package com.domain.crm;

import com.domain.auth.permissions.Authorities;
import com.domain.auth.roles.Roles;
import com.domain.system.company.Company;
import com.testsupport.AbstractIntegrationTest;
import com.testsupport.AuthTestHelper;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;

@QuarkusTest
class PersonRolesIntegrationTest extends AbstractIntegrationTest {

    @Test
    void shouldCreateDeactivateAndReactivateClientAndSupplierRolesWithoutDeletingRecords() {
        Company company = seeder.createCompany("CRM Roles LTDA", "CRM", true);
        Roles admin = seeder.getAdminRole();
        seeder.createUser("crm-admin", "Admin@123", admin, company);

        String token = AuthTestHelper.loginAndGetBearerCookie("crm-admin", "Admin@123", company.id);

        Long personId = given()
                .cookie("Bearer", token)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "name", "Pessoa Multi Papel",
                        "email", "multipapel@test.com"
                ))
                .when()
                .post("/person/digital")
                .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");

        // 1. Activate both CLIENT and SUPPLIER
        var createdRoles = given()
                .cookie("Bearer", token)
                .contentType(ContentType.JSON)
                .body(Map.of("client", true, "supplier", true))
                .when()
                .put("/person/" + personId + "/roles")
                .then()
                .statusCode(200)
                .body("personId", equalTo(personId.intValue()))
                .body("clientId", notNullValue())
                .body("clientStatus", equalTo("ACTIVE"))
                .body("supplierId", notNullValue())
                .body("supplierStatus", equalTo("ACTIVE"))
                .extract()
                .jsonPath();

        Long clientId = createdRoles.getLong("clientId");
        Long supplierId = createdRoles.getLong("supplierId");

        // 2. Partial update: deactivate CLIENT only (SUPPLIER stays ACTIVE)
        given()
                .cookie("Bearer", token)
                .contentType(ContentType.JSON)
                .body(Map.of("client", false))
                .when()
                .put("/person/" + personId + "/roles")
                .then()
                .statusCode(200)
                .body("clientId", equalTo(clientId.intValue()))
                .body("clientStatus", equalTo("INACTIVE"))
                .body("supplierId", equalTo(supplierId.intValue()))
                .body("supplierStatus", equalTo("ACTIVE"));

        // 3. Reactivate CLIENT: must reuse same clientId (no DELETE / recreate)
        Long reactivatedClientId = given()
                .cookie("Bearer", token)
                .contentType(ContentType.JSON)
                .body(Map.of("client", true))
                .when()
                .put("/person/" + personId + "/roles")
                .then()
                .statusCode(200)
                .body("clientId", equalTo(clientId.intValue()))
                .body("clientStatus", equalTo("ACTIVE"))
                .body("supplierId", equalTo(supplierId.intValue()))
                .body("supplierStatus", equalTo("ACTIVE"))
                .extract()
                .jsonPath()
                .getLong("clientId");

        assertEquals(clientId, reactivatedClientId);
    }

    @Test
    void shouldHandleNonExistingRoleDeactivationValidationErrorsAndPermissions() {
        Company companyA = seeder.createCompany("CRM A LTDA", "CRMA", true);
        Company companyB = seeder.createCompany("CRM B LTDA", "CRMB", true);
        Roles admin = seeder.getAdminRole();
        Roles restricted = seeder.createRoleWithAuthorities("PERSON_CREATOR_ONLY", List.of(Authorities.POST_PERSON));

        seeder.createUser("crm-admin-a", "Admin@123", admin, companyA);
        seeder.createUser("crm-admin-b", "Admin@123", admin, companyB);
        seeder.createUser("crm-restricted", "User@123", restricted, companyA);

        String tokenA = AuthTestHelper.loginAndGetBearerCookie("crm-admin-a", "Admin@123", companyA.id);
        String tokenB = AuthTestHelper.loginAndGetBearerCookie("crm-admin-b", "Admin@123", companyB.id);
        String restrictedToken = AuthTestHelper.loginAndGetBearerCookie("crm-restricted", "User@123", companyA.id);

        Long personAId = given()
                .cookie("Bearer", tokenA)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "name", "Pessoa Tenant A",
                        "email", "tenanta@test.com"
                ))
                .when()
                .post("/person/digital")
                .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");

        // Deactivating a non-existent supplier role keeps supplier null
        given()
                .cookie("Bearer", tokenA)
                .contentType(ContentType.JSON)
                .body(Map.of("supplier", false))
                .when()
                .put("/person/" + personAId + "/roles")
                .then()
                .statusCode(200)
                .body("clientId", nullValue())
                .body("supplierId", nullValue());

        // Empty payload (both null) -> 400
        given()
                .cookie("Bearer", tokenA)
                .contentType(ContentType.JSON)
                .body("{}")
                .when()
                .put("/person/" + personAId + "/roles")
                .then()
                .statusCode(400);

        // Cross-tenant access -> 404
        given()
                .cookie("Bearer", tokenB)
                .contentType(ContentType.JSON)
                .body(Map.of("client", true))
                .when()
                .put("/person/" + personAId + "/roles")
                .then()
                .statusCode(404);

        // Missing PUT-PERSON_ROLE authority -> 403
        given()
                .cookie("Bearer", restrictedToken)
                .contentType(ContentType.JSON)
                .body(Map.of("client", true))
                .when()
                .put("/person/" + personAId + "/roles")
                .then()
                .statusCode(403);
    }
}
