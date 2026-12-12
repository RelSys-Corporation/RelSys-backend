package com.infrastructure;

import com.testsupport.AbstractIntegrationTest;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class FlywaySchemaIntegrationTest extends AbstractIntegrationTest {

    @Inject
    EntityManager em;

    @Test
    void shouldApplyFlywayV1AndPopulateCoreCatalogSeeds() {
        Long messageCount = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM SYSTEM.MESSAGE").getSingleResult()).longValue();
        Long entityCount = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM SYSTEM.MESSAGE_ENTITY").getSingleResult()).longValue();
        Long propertyCount = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM SYSTEM.MESSAGE_PROPERTY").getSingleResult()).longValue();

        assertEquals(5L, messageCount);
        assertTrue(entityCount >= 30L);
        assertEquals(8L, propertyCount);

        @SuppressWarnings("unchecked")
        List<String> originPolicies = em.createNativeQuery("SELECT CODE FROM SYSTEM.ORIGIN_POLICY ORDER BY CODE")
                .getResultList();
        assertEquals(List.of("PURCHASE_RECEIPT", "SALE"), originPolicies);

        Long adminRoleCount = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM AUTH.ROLES WHERE NAME = 'ADMIN'")
                .getSingleResult()).longValue();
        assertEquals(1L, adminRoleCount);

        Long permissionsCount = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM AUTH.PERMISSIONS")
                .getSingleResult()).longValue();
        Long adminPermissionsCount = ((Number) em.createNativeQuery("""
                SELECT COUNT(*)
                  FROM AUTH.ROLES_PERMISSIONS rp
                  JOIN AUTH.ROLES r ON r.ID = rp.ROLE_ID
                 WHERE r.NAME = 'ADMIN'
                """).getSingleResult()).longValue();
        assertTrue(permissionsCount > 0L);
        assertEquals(permissionsCount, adminPermissionsCount);

        Long movementTypes = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM STOCK.MOVEMENT_TYPE")
                .getSingleResult()).longValue();
        Long saleStatuses = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM COMMERCIAL.SALE_STATUS")
                .getSingleResult()).longValue();
        Long paymentMethodTypes = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM FINANCIAL.PAYMENT_METHOD_TYPE")
                .getSingleResult()).longValue();
        Long financialTitleStatuses = ((Number) em.createNativeQuery("SELECT COUNT(*) FROM FINANCIAL.FINANCIAL_TITLE_STATUS")
                .getSingleResult()).longValue();

        assertEquals(5L, movementTypes);
        assertEquals(2L, saleStatuses);
        assertEquals(2L, paymentMethodTypes);
        assertEquals(4L, financialTitleStatuses);
    }
}
