package com.domain.financial;

import com.domain.financial.cashMovement.CashMovement;
import com.domain.financial.cashMovement.services.CashMovementService;
import com.domain.financial.cashProcess.CashProcess;
import com.domain.financial.cashProcess.dtos.internal.InternalCashProcessItemDto;
import com.domain.financial.cashProcess.services.CashProcessService;
import com.domain.financial.financialAccount.FinancialAccount;
import com.domain.financial.financialTitle.FinancialTitle;
import com.domain.financial.financialTitle.constants.FinancialTitleStatus;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleDto;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleOriginDto;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleResultDto;
import com.domain.financial.financialTitle.services.FinancialTitleService;
import com.domain.financial.paymentMethod.PaymentMethod;
import com.domain.financial.treasuryAccount.TreasuryAccount;
import com.domain.system.company.Company;
import com.domain.system.documentOrigin.DocumentOrigin;
import com.domain.system.originPolicy.OriginPolicy;
import com.testsupport.AbstractIntegrationTest;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.enterprise.context.control.ActivateRequestContext;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import jakarta.transaction.Transactional;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@QuarkusTest
class FinancialFlowIntegrationTest extends AbstractIntegrationTest {

    @InjectMock
    JsonWebToken jwt;

    @Inject
    EntityManager em;

    @Inject
    FinancialTitleService financialTitleService;

    @Inject
    CashProcessService cashProcessService;

    @Inject
    CashMovementService cashMovementService;

    @Test
    void shouldExecuteTitleToCashProcessToCashMovementForReceivableAndPayable() {
        Company company = seeder.createCompany("Financeiro Teste LTDA", "Fin", true);
        Long receivableAccountId = seeder.insertFinancialAccount(company.id, "Caixa Receitas", "R");
        Long payableAccountId = seeder.insertFinancialAccount(company.id, "Caixa Despesas", "P");
        Long treasuryAccountId = seeder.insertTreasuryAccount(company.id, "Caixa Principal");
        Long paymentMethodId = seeder.insertPaymentMethod(company.id, "Boleto", "BL", treasuryAccountId);

        when(jwt.containsClaim("companyId")).thenReturn(true);
        when(jwt.getClaim("companyId")).thenReturn(company.id);

        CashMovement receivableMovement = executeFullFlow(receivableAccountId, paymentMethodId, treasuryAccountId, new BigDecimal("100.00"), new BigDecimal("5.00"), new BigDecimal("2.00"));
        CashMovement payableMovement = executeFullFlow(payableAccountId, paymentMethodId, treasuryAccountId, new BigDecimal("50.00"), BigDecimal.ZERO, BigDecimal.ZERO);

        assertNotNull(receivableMovement.id);
        assertEquals("I", receivableMovement.fluxAcronym);
        assertEquals(treasuryAccountId, receivableMovement.treasuryAccount.id);
        // totalValue = paidValue (100) + interest (2) - discount (5) = 97
        assertEquals(0, new BigDecimal("97.00").compareTo(receivableMovement.value));

        assertNotNull(payableMovement.id);
        assertEquals("O", payableMovement.fluxAcronym);
        assertEquals(treasuryAccountId, payableMovement.treasuryAccount.id);
        assertEquals(0, new BigDecimal("50.00").compareTo(payableMovement.value));
    }

    @Test
    void paymentMethodShouldAllowOptionalOrSameCompanyTreasuryAccountAndRejectCrossTenant() {
        Company companyA = seeder.createCompany("Tesouraria A LTDA", "TesA", true);
        Company companyB = seeder.createCompany("Tesouraria B LTDA", "TesB", true);

        Long treasuryAId = seeder.insertTreasuryAccount(companyA.id, "Conta Tesouraria A");
        Long treasuryBId = seeder.insertTreasuryAccount(companyB.id, "Conta Tesouraria B");

        Long pmWithoutTreasuryId = seeder.insertPaymentMethod(companyA.id, "Crediário", "CR");
        Long pmWithTreasuryId = seeder.insertPaymentMethod(companyA.id, "PIX", "PX", treasuryAId);

        when(jwt.containsClaim("companyId")).thenReturn(true);
        when(jwt.getClaim("companyId")).thenReturn(companyA.id);

        assertPaymentMethodTreasuryMapping(pmWithoutTreasuryId, pmWithTreasuryId, treasuryAId);

        assertThrows(PersistenceException.class, () ->
                seeder.insertPaymentMethod(companyA.id, "PIX Cruzado", "PC", treasuryBId)
        );
    }

    @Test
    void cashMovementShouldEnforceSameCompanyTreasuryAccount() {
        Company companyA = seeder.createCompany("Caixa A LTDA", "CxA", true);
        Company companyB = seeder.createCompany("Caixa B LTDA", "CxB", true);

        Long treasuryBId = seeder.insertTreasuryAccount(companyB.id, "Conta Tesouraria B");
        Long paymentMethodAId = seeder.insertPaymentMethod(companyA.id, "Dinheiro", "DN");
        Long cashProcessAId = insertCashProcess(companyA.id, paymentMethodAId, new BigDecimal("75.00"));

        assertThrows(PersistenceException.class, () ->
                insertCashMovement(companyA.id, cashProcessAId, treasuryBId, "I", new BigDecimal("75.00"))
        );
    }

    @Test
    void databaseShouldEnforcePayedValueLessThanOrEqualToValueOnFinancialTitle() {
        Company company = seeder.createCompany("Empresa Check Title", "Chk", true);
        Long accountId = seeder.insertFinancialAccount(company.id, "Conta Principal", "R");
        Long originId = seeder.insertDocumentOrigin(company.id, "SALE");
        Long batchId = insertFinancialTitleBatch(company.id);

        assertThrows(PersistenceException.class, () ->
                insertFinancialTitle(company.id, accountId, batchId, originId, new BigDecimal("100.00"), new BigDecimal("150.00"))
        );
        assertDoesNotThrow(() ->
                insertFinancialTitle(company.id, accountId, batchId, originId, new BigDecimal("100.00"), new BigDecimal("100.00"))
        );
    }

    @ActivateRequestContext
    @Transactional
    void assertPaymentMethodTreasuryMapping(Long pmWithoutTreasuryId, Long pmWithTreasuryId, Long expectedTreasuryId) {
        PaymentMethod pmWithoutTreasury = PaymentMethod.getByIdOrThrow(pmWithoutTreasuryId);
        PaymentMethod pmWithTreasury = PaymentMethod.getByIdOrThrow(pmWithTreasuryId);

        assertNull(pmWithoutTreasury.treasuryAccount);
        assertNotNull(pmWithTreasury.treasuryAccount);
        assertEquals(expectedTreasuryId, pmWithTreasury.treasuryAccount.id);
    }

    @ActivateRequestContext
    @Transactional
    CashMovement executeFullFlow(
            Long financialAccountId,
            Long paymentMethodId,
            Long treasuryAccountId,
            BigDecimal paidValue,
            BigDecimal discountValue,
            BigDecimal interestValue
    ) {
        FinancialAccount account = FinancialAccount.findById(financialAccountId);
        PaymentMethod paymentMethod = PaymentMethod.getByIdOrThrow(paymentMethodId);
        TreasuryAccount treasuryAccount = TreasuryAccount.getByIdOrThrow(treasuryAccountId);
        DocumentOrigin origin = DocumentOrigin.create(OriginPolicy.Code.SALE);
        FinancialTitleStatus pending = FinancialTitleStatus.of(FinancialTitleStatus.Type.PENDING);

        InternalFinancialTitleDto titleDto = new InternalFinancialTitleDto(
                account,
                BigDecimal.ONE,
                null,
                pending,
                new BigDecimal("100.00"),
                BigDecimal.ZERO,
                LocalDateTime.now().plusDays(7),
                null
        );

        InternalFinancialTitleResultDto titleResult = financialTitleService.createFinancialTitle(
                List.of(titleDto),
                new InternalFinancialTitleOriginDto(origin)
        );

        assertNotNull(titleResult.batch().id);
        assertEquals(1, titleResult.financialTitle().size());
        FinancialTitle title = titleResult.financialTitle().getFirst();
        assertNotNull(title.id);

        InternalCashProcessItemDto itemDto = new InternalCashProcessItemDto(
                title,
                BigDecimal.ONE,
                paidValue,
                discountValue,
                interestValue
        );

        CashProcess cashProcess = cashProcessService.createCashProcess(paymentMethod, List.of(itemDto));
        assertNotNull(cashProcess.id);

        CashMovement movement = cashMovementService.createCashMovement(
                cashProcess,
                treasuryAccount,
                account.fluxAcronym.equals("R") ? "I" : "O"
        );
        // Materialize lazy relation ID before request/transaction closes
        assertNotNull(movement.treasuryAccount.id);
        return movement;
    }

    @Transactional
    Long insertCashProcess(Long companyId, Long paymentMethodId, BigDecimal totalValue) {
        return ((Number) em.createNativeQuery("""
                        INSERT INTO FINANCIAL.CASH_PROCESS (COMPANY_ID, PAYMENT_METHOD_ID, TOTAL_VALUE)
                        VALUES (:companyId, :paymentMethodId, :totalValue)
                        RETURNING ID
                        """)
                .setParameter("companyId", companyId)
                .setParameter("paymentMethodId", paymentMethodId)
                .setParameter("totalValue", totalValue)
                .getSingleResult()).longValue();
    }

    @Transactional
    void insertCashMovement(Long companyId, Long cashProcessId, Long treasuryAccountId, String fluxAcronym, BigDecimal value) {
        em.createNativeQuery("""
                INSERT INTO FINANCIAL.CASH_MOVEMENT (COMPANY_ID, CASH_PROCESS_ID, TREASURY_ACCOUNT_ID, FLUX_ACRONYM, VALUE)
                VALUES (:companyId, :cashProcessId, :treasuryAccountId, :fluxAcronym, :value)
                """)
                .setParameter("companyId", companyId)
                .setParameter("cashProcessId", cashProcessId)
                .setParameter("treasuryAccountId", treasuryAccountId)
                .setParameter("fluxAcronym", fluxAcronym)
                .setParameter("value", value)
                .executeUpdate();
    }

    @Transactional
    Long insertFinancialTitleBatch(Long companyId) {
        return ((Number) em.createNativeQuery("""
                        INSERT INTO FINANCIAL.FINANCIAL_TITLE_BATCH (COMPANY_ID)
                        VALUES (:companyId)
                        RETURNING ID
                        """)
                .setParameter("companyId", companyId)
                .getSingleResult()).longValue();
    }

    @Transactional
    void insertFinancialTitle(
            Long companyId,
            Long accountId,
            Long batchId,
            Long originId,
            BigDecimal value,
            BigDecimal payedValue
    ) {
        em.createNativeQuery("""
                INSERT INTO FINANCIAL.FINANCIAL_TITLE (
                    COMPANY_ID, FINANCIAL_ACCOUNT_ID, INSTALLMENT, FINANCIAL_TITLE_BATCH_ID,
                    DOCUMENT_ORIGIN_ID, FINANCIAL_TITLE_STATUS_ID, VALUE, PAYED_VALUE, EXPIRATION_DATE
                )
                VALUES (:companyId, :accountId, 1, :batchId, :originId, 1, :value, :payedValue, CURRENT_TIMESTAMP + INTERVAL '5 days')
                """)
                .setParameter("companyId", companyId)
                .setParameter("accountId", accountId)
                .setParameter("batchId", batchId)
                .setParameter("originId", originId)
                .setParameter("value", value)
                .setParameter("payedValue", payedValue)
                .executeUpdate();
    }
}
