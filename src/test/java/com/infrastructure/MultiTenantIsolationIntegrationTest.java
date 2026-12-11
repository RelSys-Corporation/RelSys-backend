package com.infrastructure;

import com.domain.auth.roles.Roles;
import com.domain.system.company.Company;
import com.testsupport.AbstractIntegrationTest;
import com.testsupport.AuthTestHelper;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class MultiTenantIsolationIntegrationTest extends AbstractIntegrationTest {

    @Test
    void shouldIsolateProductsWarehousesAndStockBetweenCompanies() {
        Company companyA = seeder.createCompany("Tenant Alpha SA", "Alpha", true);
        Company companyB = seeder.createCompany("Tenant Beta SA", "Beta", true);

        Roles admin = seeder.getAdminRole();
        seeder.createUser("user-a", "PassA@123", admin, companyA);
        seeder.createUser("user-b", "PassB@123", admin, companyB);

        Long supplierAId = seeder.insertSupplier(companyA.id, "Fornecedor A", "forn-a@test.com");
        Long paymentMethodBId = seeder.insertPaymentMethod(companyB.id, "Dinheiro B", "DB");

        String tokenA = AuthTestHelper.loginAndGetBearerCookie("user-a", "PassA@123", companyA.id);
        String tokenB = AuthTestHelper.loginAndGetBearerCookie("user-b", "PassB@123", companyB.id);

        Long productAId = given()
                .cookie("Bearer", tokenA)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "name", "Produto Exclusivo A",
                        "supplierId", supplierAId,
                        "barcode", "",
                        "price", new BigDecimal("50.00")
                ))
                .when()
                .post("/product")
                .then()
                .statusCode(201)
                .extract()
                .jsonPath()
                .getLong("id");

        given()
                .cookie("Bearer", tokenA)
                .contentType(ContentType.JSON)
                .body(Map.of("name", "Armazem Alpha"))
                .when()
                .post("/warehouse")
                .then()
                .statusCode(201);

        // Tenant A sees its own records
        given()
                .cookie("Bearer", tokenA)
                .when()
                .get("/product")
                .then()
                .statusCode(200)
                .body("size()", equalTo(1))
                .body("[0].name", equalTo("Produto Exclusivo A"));

        // Tenant B must not see Tenant A's products, warehouses, or stock
        given()
                .cookie("Bearer", tokenB)
                .when()
                .get("/product")
                .then()
                .statusCode(200)
                .body("size()", equalTo(0));

        given()
                .cookie("Bearer", tokenB)
                .when()
                .get("/warehouse/all")
                .then()
                .statusCode(200)
                .body("size()", equalTo(0));

        given()
                .cookie("Bearer", tokenB)
                .when()
                .get("/stock/product/" + productAId)
                .then()
                .statusCode(404);

        given()
                .cookie("Bearer", tokenB)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "paymentMethodId", paymentMethodBId,
                        "discountPercentage", BigDecimal.ZERO,
                        "products", new Object[]{
                                Map.of(
                                        "productId", productAId,
                                        "quantity", BigDecimal.ONE,
                                        "discountPercentage", BigDecimal.ZERO
                                )
                        }
                ))
                .when()
                .post("/sale")
                .then()
                .statusCode(404);
    }
}
