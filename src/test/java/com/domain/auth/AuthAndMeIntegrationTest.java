package com.domain.auth;

import com.domain.auth.roles.Roles;
import com.domain.auth.users.Users;
import com.domain.system.company.Company;
import com.testsupport.AbstractIntegrationTest;
import com.testsupport.AuthTestHelper;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class AuthAndMeIntegrationTest extends AbstractIntegrationTest {

    @Test
    void shouldCreateFirstUserOnlyOnce() {
        Roles admin = seeder.getAdminRole();

        given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "userName", "first-admin",
                        "userPassword", "Secret@123",
                        "roleId", admin.id
                ))
                .when()
                .post("/user/first")
                .then()
                .statusCode(201)
                .header("Location", containsString("/user/"));

        given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "userName", "second-admin",
                        "userPassword", "Secret@123",
                        "roleId", admin.id
                ))
                .when()
                .post("/user/first")
                .then()
                .statusCode(500);
    }

    @Test
    void shouldLoginReturnBearerCookieAndExposeUserCompaniesAndPermissions() {
        Company companyA = seeder.createCompany("Empresa Alpha LTDA", "Alpha", true);
        Company companyB = seeder.createCompany("Empresa Beta LTDA", "Beta", true);
        Roles admin = seeder.getAdminRole();
        seeder.createUser("alice", "Pass@123", admin, companyA);

        Response loginResponse = given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "userName", "alice",
                        "userPassword", "Pass@123",
                        "companyId", companyA.id
                ))
                .when()
                .post("/auth/login");

        loginResponse.then().statusCode(200);
        String bearer = loginResponse.getCookie("Bearer");
        assertNotNull(bearer);
        assertFalse(bearer.isBlank());
        assertTrue(loginResponse.getDetailedCookie("Bearer").isHttpOnly());

        given()
                .cookie("Bearer", bearer)
                .when()
                .get("/me/companies")
                .then()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].companyName", equalTo("Empresa Alpha LTDA"))
                .body("[0].companyId", equalTo(companyA.id.intValue()))
                .body("companyName", not(hasItem("Empresa Beta LTDA")));

        given()
                .cookie("Bearer", bearer)
                .when()
                .get("/me/permissions")
                .then()
                .statusCode(200)
                .body("size()", greaterThan(0));
    }

    @Test
    void shouldRejectInvalidPasswordAndUnauthenticatedMeRequests() {
        Company company = seeder.createCompany("Empresa Teste LTDA", "Teste", true);
        Roles admin = seeder.getAdminRole();
        Users user = seeder.createUser("bob", "Correct@123", admin, company);
        assertNotNull(user.id);

        given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "userName", "bob",
                        "userPassword", "WrongPass",
                        "companyId", company.id
                ))
                .when()
                .post("/auth/login")
                .then()
                .statusCode(401);

        given()
                .when()
                .get("/me/companies")
                .then()
                .statusCode(401);
    }

    @Test
    void shouldAllowAdminToUpdateUserCompanies() {
        Company companyA = seeder.createCompany("Matriz A", "A", true);
        Company companyB = seeder.createCompany("Filial B", "B", false);
        Roles admin = seeder.getAdminRole();
        seeder.createUser("admin-user", "Admin@123", admin, companyA);
        Users target = seeder.createUser("target-user", "Target@123", admin);

        String adminToken = AuthTestHelper.loginAndGetBearerCookie("admin-user", "Admin@123", companyA.id);

        given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body("[" + companyA.id + "," + companyB.id + "]")
                .when()
                .put("/user/" + target.id + "/companies")
                .then()
                .statusCode(200);

        String targetToken = AuthTestHelper.loginAndGetBearerCookie("target-user", "Target@123", companyB.id);

        given()
                .cookie("Bearer", targetToken)
                .when()
                .get("/me/companies")
                .then()
                .statusCode(200)
                .body("size()", equalTo(2));
    }
}
