package com.domain.auth;

import com.domain.auth.permissions.Authorities;
import com.domain.auth.roles.Roles;
import com.domain.system.company.Company;
import com.testsupport.AbstractIntegrationTest;
import com.testsupport.AuthTestHelper;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class RbacRegressionIntegrationTest extends AbstractIntegrationTest {

    @Inject
    EntityManager em;

    @Test
    void allRolesAllowedAuthoritiesMustExistInSeededDatabaseAndBeAssignedToAdmin() throws Exception {
        Set<String> declaredAuthorities = collectRolesAllowedFromDomainResources();
        assertFalse(declaredAuthorities.isEmpty(), "Expected @RolesAllowed annotations in domain resources");

        @SuppressWarnings("unchecked")
        List<String> adminAuthorities = em.createNativeQuery("""
                SELECT p.METHOD_NAME || '-' || pe.NAME
                  FROM AUTH.ROLES_PERMISSIONS rp
                  JOIN AUTH.ROLES r ON r.ID = rp.ROLE_ID
                  JOIN AUTH.PERMISSIONS p ON p.ID = rp.PERMISSION_ID
                  JOIN AUTH.PERMISSIONS_ENTITIES pe ON pe.ID = p.PERMISSION_ENTITY_ID
                 WHERE r.NAME = 'ADMIN'
                """).getResultList();

        Set<String> adminSet = new HashSet<>(adminAuthorities);
        for (String authority : declaredAuthorities) {
            assertTrue(
                    adminSet.contains(authority),
                    "Authority @" + authority + " used in @RolesAllowed is missing from V1 ADMIN seed (issue #20 regression)"
            );
        }
    }

    @Test
    void adminShouldAccessAllProtectedEndpointsAndRestrictedRoleShouldReceive403() {
        Company company = seeder.createCompany("Empresa RBAC LTDA", "RBAC", true);
        Roles admin = seeder.getAdminRole();
        Roles viewer = seeder.createRoleWithAuthorities("PRODUCT_VIEWER", List.of(Authorities.GET_PRODUCT));

        seeder.createUser("rbac-admin", "Admin@123", admin, company);
        seeder.createUser("rbac-viewer", "Viewer@123", viewer, company);

        Long supplierId = seeder.insertSupplier(company.id, "Fornecedor RBAC", "rbac-sup@test.com");

        String adminToken = AuthTestHelper.loginAndGetBearerCookie("rbac-admin", "Admin@123", company.id);
        String viewerToken = AuthTestHelper.loginAndGetBearerCookie("rbac-viewer", "Viewer@123", company.id);

        // Endpoints previously broken in issue #20 must succeed for ADMIN
        Long productId = given()
                .cookie("Bearer", adminToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "name", "Produto RBAC",
                        "supplierId", supplierId,
                        "barcode", "",
                        "price", new BigDecimal("25.00")
                ))
                .when()
                .post("/product")
                .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");

        String generatedBarcode = String.format("%013d", productId);

        given().cookie("Bearer", adminToken)
                .when().get("/product")
                .then().statusCode(200);

        given().cookie("Bearer", adminToken)
                .queryParam("barcode", generatedBarcode)
                .when().get("/product/barcode")
                .then().statusCode(200);

        given().cookie("Bearer", adminToken)
                .when().get("/stock/product/" + productId)
                .then().statusCode(200);

        given().cookie("Bearer", adminToken)
                .when().get("/role/all")
                .then().statusCode(200);

        given().cookie("Bearer", adminToken)
                .when().get("/role/" + viewer.id)
                .then().statusCode(200)
                .body("name", equalTo("PRODUCT_VIEWER"));

        // Restricted role can access GET /product, but receives 403 on unauthorized endpoints
        given().cookie("Bearer", viewerToken)
                .when().get("/product")
                .then().statusCode(200);

        given().cookie("Bearer", viewerToken)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "name", "Produto Bloqueado",
                        "supplierId", supplierId,
                        "barcode", "",
                        "price", new BigDecimal("10.00")
                ))
                .when().post("/product")
                .then().statusCode(403)
                .body("status", equalTo(403));

        given().cookie("Bearer", viewerToken)
                .when().get("/stock/product/" + productId)
                .then().statusCode(403);

        given().cookie("Bearer", viewerToken)
                .when().get("/role/" + viewer.id)
                .then().statusCode(403);

        given().cookie("Bearer", viewerToken)
                .contentType(ContentType.JSON)
                .body("[]")
                .when().post("/role/" + viewer.id + "/permissions")
                .then().statusCode(403);

        // Anonymous request receives 401
        given()
                .when().get("/product")
                .then().statusCode(401);
    }

    private static Set<String> collectRolesAllowedFromDomainResources() throws Exception {
        Set<String> authorities = new TreeSet<>();
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        Enumeration<URL> roots = cl.getResources("com/domain");
        while (roots.hasMoreElements()) {
            URL url = roots.nextElement();
            if (!"file".equals(url.getProtocol())) {
                continue;
            }
            Path rootPath = Path.of(url.toURI());
            try (Stream<Path> walk = Files.walk(rootPath)) {
                List<Path> classFiles = walk
                        .filter(p -> p.toString().endsWith(".class") && !p.getFileName().toString().contains("$"))
                        .toList();
                for (Path classFile : classFiles) {
                    String relative = rootPath.relativize(classFile).toString();
                    String className = "com.domain." + relative
                            .replace('/', '.')
                            .replace('\\', '.')
                            .replaceAll("\\.class$", "");
                    Class<?> clazz = Class.forName(className, false, cl);
                    RolesAllowed classAnnotation = clazz.getAnnotation(RolesAllowed.class);
                    if (classAnnotation != null) {
                        authorities.addAll(Arrays.asList(classAnnotation.value()));
                    }
                    for (Method method : clazz.getDeclaredMethods()) {
                        RolesAllowed methodAnnotation = method.getAnnotation(RolesAllowed.class);
                        if (methodAnnotation != null) {
                            authorities.addAll(Arrays.asList(methodAnnotation.value()));
                        }
                    }
                }
            }
        }
        return authorities;
    }
}
