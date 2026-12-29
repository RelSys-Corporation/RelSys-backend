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

        Long treasuryEntityCount = ((Number) em.createNativeQuery("""
                SELECT COUNT(*)
                  FROM SYSTEM.MESSAGE_ENTITY
                 WHERE NAME = 'TREASURY_ACCOUNT'
                """).getSingleResult()).longValue();
        assertEquals(1L, treasuryEntityCount);

        @SuppressWarnings("unchecked")
        List<Object[]> treasuryAccountColumns = em.createNativeQuery("""
                SELECT column_name, is_nullable, column_default
                  FROM information_schema.columns
                 WHERE table_schema = 'financial'
                   AND table_name = 'treasury_account'
                   AND column_name IN ('name', 'active')
                 ORDER BY column_name
                """).getResultList();
        assertEquals(2, treasuryAccountColumns.size());
        assertEquals("active", treasuryAccountColumns.get(0)[0]);
        assertEquals("NO", treasuryAccountColumns.get(0)[1]);
        assertNotNull(treasuryAccountColumns.get(0)[2]);
        assertTrue(treasuryAccountColumns.get(0)[2].toString().contains("true"));
        assertEquals("name", treasuryAccountColumns.get(1)[0]);
        assertEquals("NO", treasuryAccountColumns.get(1)[1]);

        String paymentMethodTreasuryNullable = (String) em.createNativeQuery("""
                SELECT is_nullable
                  FROM information_schema.columns
                 WHERE table_schema = 'financial'
                   AND table_name = 'payment_method'
                   AND column_name = 'treasury_account_id'
                """).getSingleResult();
        assertEquals("YES", paymentMethodTreasuryNullable);

        String cashMovementTreasuryNullable = (String) em.createNativeQuery("""
                SELECT is_nullable
                  FROM information_schema.columns
                 WHERE table_schema = 'financial'
                   AND table_name = 'cash_movement'
                   AND column_name = 'treasury_account_id'
                """).getSingleResult();
        assertEquals("NO", cashMovementTreasuryNullable);

        Long cashMovementLegacyFinancialAccountCount = ((Number) em.createNativeQuery("""
                SELECT COUNT(*)
                  FROM information_schema.columns
                 WHERE table_schema = 'financial'
                   AND table_name = 'cash_movement'
                   AND column_name = 'financial_account_id'
                """).getSingleResult()).longValue();
        assertEquals(0L, cashMovementLegacyFinancialAccountCount);

        Long ledgerAccountTableCount = ((Number) em.createNativeQuery("""
                SELECT COUNT(*)
                  FROM information_schema.tables
                 WHERE table_schema = 'accounting'
                   AND table_name = 'ledger_account'
                """).getSingleResult()).longValue();
        assertEquals(1L, ledgerAccountTableCount);

        Long ledgerEntityCount = ((Number) em.createNativeQuery("""
                SELECT COUNT(*)
                  FROM SYSTEM.MESSAGE_ENTITY
                 WHERE NAME = 'LEDGER_ACCOUNT'
                """).getSingleResult()).longValue();
        assertEquals(1L, ledgerEntityCount);

        Long financialTitleLedgerAccountColumn = ((Number) em.createNativeQuery("""
                SELECT COUNT(*)
                  FROM information_schema.columns
                 WHERE table_schema = 'financial'
                   AND table_name = 'financial_title'
                   AND column_name = 'ledger_account_id'
                """).getSingleResult()).longValue();
        assertEquals(1L, financialTitleLedgerAccountColumn);

        Long financialTitlePaidValueColumn = ((Number) em.createNativeQuery("""
                SELECT COUNT(*)
                  FROM information_schema.columns
                 WHERE table_schema = 'financial'
                   AND table_name = 'financial_title'
                   AND column_name = 'paid_value'
                """).getSingleResult()).longValue();
        assertEquals(1L, financialTitlePaidValueColumn);

        Long financialTitleLegacyPayedValueColumn = ((Number) em.createNativeQuery("""
                SELECT COUNT(*)
                  FROM information_schema.columns
                 WHERE table_schema = 'financial'
                   AND table_name = 'financial_title'
                   AND column_name = 'payed_value'
                """).getSingleResult()).longValue();
        assertEquals(0L, financialTitleLegacyPayedValueColumn);

        Long stockMovementProductBatchFk = ((Number) em.createNativeQuery("""
                SELECT COUNT(*)
                  FROM information_schema.table_constraints
                 WHERE table_schema = 'stock'
                   AND table_name = 'stock_movement'
                   AND constraint_name = 'fk_stock_movement_to_product_batch_id'
                   AND constraint_type = 'FOREIGN KEY'
                """).getSingleResult()).longValue();
        assertEquals(1L, stockMovementProductBatchFk);
    }
}
