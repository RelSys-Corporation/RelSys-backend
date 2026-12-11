package com.domain.commercial.sale;

import com.domain.auth.roles.Roles;
import com.domain.system.company.Company;
import com.testsupport.AbstractIntegrationTest;
import com.testsupport.AuthTestHelper;
import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.transaction.Transactional;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class SaleFifoFlowIntegrationTest extends AbstractIntegrationTest {

    @Inject
    EntityManager em;

    @Test
    void shouldAllocateBatchesUsingFifoByExpirationDateAndUpdateStock() {
        Company company = seeder.createCompany("Comercial FIFO LTDA", "FIFO", true);
        Roles admin = seeder.getAdminRole();
        seeder.createUser("seller", "Seller@123", admin, company);

        Long supplierId = seeder.insertSupplier(company.id, "Fornecedor FIFO", "fifo-sup@test.com");
        Long clientId = seeder.insertClient(company.id, "Cliente FIFO", "fifo-cli@test.com");
        Long paymentMethodId = seeder.insertPaymentMethod(company.id, "PIX", "PX");

        String token = AuthTestHelper.loginAndGetBearerCookie("seller", "Seller@123", company.id);

        Long productId = given()
                .cookie("Bearer", token)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "name", "Produto Perecivel",
                        "supplierId", supplierId,
                        "barcode", "",
                        "price", new BigDecimal("20.00")
                ))
                .when().post("/product")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");

        Long warehouseId = given()
                .cookie("Bearer", token)
                .contentType(ContentType.JSON)
                .body(Map.of("name", "CD Principal"))
                .when().post("/warehouse")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");

        Long locationId = given()
                .cookie("Bearer", token)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "street", "A1",
                        "rack", "R1",
                        "level", "N1",
                        "position", "P1",
                        "active", true
                ))
                .when().post("/warehouse/" + warehouseId + "/location")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");

        LocalDateTime soonExpiration = LocalDateTime.now().plusDays(10).withNano(0);
        LocalDateTime laterExpiration = LocalDateTime.now().plusDays(30).withNano(0);

        // Batch 1 (farther expiration) received first, Batch 2 (sooner expiration) received second, Batch 3 (null expiration)
        Long laterBatchId = receiveBatch(token, productId, supplierId, warehouseId, locationId, new BigDecimal("10"), laterExpiration);
        Long soonBatchId = receiveBatch(token, productId, supplierId, warehouseId, locationId, new BigDecimal("5"), soonExpiration);
        Long noExpBatchId = receiveBatch(token, productId, supplierId, warehouseId, locationId, new BigDecimal("4"), null);

        // Sell 7 units -> must consume all 5 from soonBatchId and 2 from laterBatchId
        Long saleId = given()
                .cookie("Bearer", token)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "clientId", clientId,
                        "paymentMethodId", paymentMethodId,
                        "discountPercentage", BigDecimal.ZERO,
                        "products", List.of(Map.of(
                                "productId", productId,
                                "quantity", new BigDecimal("7"),
                                "discountPercentage", BigDecimal.ZERO
                        ))
                ))
                .when().post("/sale")
                .then()
                .statusCode(201)
                .body("paymentMethod", equalTo("PIX"))
                .extract().jsonPath().getLong("id");

        // Verify persisted Sale, ProductSale, ProductSaleBatch and StockMovement records
        Long saleOutCount = ((Number) em.createNativeQuery("""
                SELECT COUNT(*)
                  FROM STOCK.STOCK_MOVEMENT sm
                  JOIN STOCK.MOVEMENT_TYPE mt ON mt.ID = sm.MOVEMENT_TYPE_ID
                 WHERE sm.COMPANY_ID = :companyId
                   AND sm.PRODUCT_ID = :productId
                   AND mt.NAME = 'SALE_OUT'
                """)
                .setParameter("companyId", company.id)
                .setParameter("productId", productId)
                .getSingleResult()).longValue();
        assertEquals(2L, saleOutCount);

        @SuppressWarnings("unchecked")
        List<Object[]> allocations = em.createNativeQuery("""
                SELECT psb.PRODUCT_BATCH_ID, psb.QUANTITY
                  FROM STOCK.PRODUCT_SALE_BATCH psb
                  JOIN COMMERCIAL.PRODUCT_SALE ps ON ps.ID = psb.PRODUCT_SALE_ID
                 WHERE ps.SALE_ID = :saleId
                 ORDER BY psb.ID
                """)
                .setParameter("saleId", saleId)
                .getResultList();

        assertEquals(2, allocations.size());
        assertEquals(soonBatchId, ((Number) allocations.get(0)[0]).longValue());
        assertEquals(0, new BigDecimal("5").compareTo((BigDecimal) allocations.get(0)[1]));
        assertEquals(laterBatchId, ((Number) allocations.get(1)[0]).longValue());
        assertEquals(0, new BigDecimal("2").compareTo((BigDecimal) allocations.get(1)[1]));

        // Verify remaining stock via GET /stock/product/{productId} (ordered by expirationDate nulls last)
        given()
                .cookie("Bearer", token)
                .when().get("/stock/product/" + productId)
                .then()
                .statusCode(200)
                .body("size()", equalTo(3))
                .body("[0].batchId", equalTo(soonBatchId.intValue()))
                .body("[0].availableQuantity", equalTo(0.0f))
                .body("[1].batchId", equalTo(laterBatchId.intValue()))
                .body("[1].availableQuantity", equalTo(8.0f))
                .body("[2].batchId", equalTo(noExpBatchId.intValue()))
                .body("[2].availableQuantity", equalTo(4.0f));

        // Attempt to sell more than total available (12) -> must return 400 and keep stock unchanged
        given()
                .cookie("Bearer", token)
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "clientId", clientId,
                        "paymentMethodId", paymentMethodId,
                        "discountPercentage", BigDecimal.ZERO,
                        "products", List.of(Map.of(
                                "productId", productId,
                                "quantity", new BigDecimal("20"),
                                "discountPercentage", BigDecimal.ZERO
                        ))
                ))
                .when().post("/sale")
                .then()
                .statusCode(400);

        given()
                .cookie("Bearer", token)
                .when().get("/stock/product/" + productId)
                .then()
                .statusCode(200)
                .body("[1].availableQuantity", equalTo(8.0f))
                .body("[2].availableQuantity", equalTo(4.0f));
    }

    @Test
    void databaseShouldEnforceSaleDiscountRangeZeroToHundred() {
        Company company = seeder.createCompany("Empresa Desconto", "Desc", true);
        Long paymentMethodId = seeder.insertPaymentMethod(company.id, "Dinheiro", "DN");
        Long originId = seeder.insertDocumentOrigin(company.id, "SALE");

        assertThrows(PersistenceException.class, () -> insertSaleWithDiscount(company.id, paymentMethodId, originId, new BigDecimal("101.00")));
        assertThrows(PersistenceException.class, () -> insertSaleWithDiscount(company.id, paymentMethodId, originId, new BigDecimal("-1.00")));
        assertDoesNotThrow(() -> insertSaleWithDiscount(company.id, paymentMethodId, originId, new BigDecimal("100.00")));
    }

    @Transactional
    void insertSaleWithDiscount(Long companyId, Long paymentMethodId, Long originId, BigDecimal discount) {
        em.createNativeQuery("""
                INSERT INTO COMMERCIAL.SALE (COMPANY_ID, PAYMENT_METHOD_ID, DOCUMENT_ORIGIN_ID, DISCOUNT_PERCENTAGE, SALE_STATUS_ID)
                VALUES (:companyId, :paymentMethodId, :originId, :discount, 1)
                """)
                .setParameter("companyId", companyId)
                .setParameter("paymentMethodId", paymentMethodId)
                .setParameter("originId", originId)
                .setParameter("discount", discount)
                .executeUpdate();
    }

    private Long receiveBatch(
            String token,
            Long productId,
            Long supplierId,
            Long warehouseId,
            Long locationId,
            BigDecimal quantity,
            LocalDateTime expirationDate
    ) {
        Map<String, Object> body = new HashMap<>();
        body.put("productId", productId);
        body.put("supplierId", supplierId);
        body.put("purchasePrice", new BigDecimal("10.00"));
        body.put("quantity", quantity);
        body.put("warehouseId", warehouseId);
        body.put("warehouseLocationId", locationId);
        body.put("expirationDate", expirationDate == null ? null : expirationDate.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));

        return given()
                .cookie("Bearer", token)
                .contentType(ContentType.JSON)
                .body(body)
                .when().post("/product/receive")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
    }
}
