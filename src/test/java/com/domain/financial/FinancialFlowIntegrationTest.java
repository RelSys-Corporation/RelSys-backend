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
        Long paymentMethodId = seeder.insertPaymentMethod(company.id, "Boleto", "BL");

        when(jwt.containsClaim("companyId")).thenReturn(true);
        when(jwt.getClaim("companyId")).thenReturn(company.id);

        CashMovement receivableMovement = executeFullFlow(receivableAccountId, paymentMethodId, new BigDecimal("100.00"), new BigDecimal("5.00"), new BigDecimal("2.00"));
        CashMovement payableMovement = executeFullFlow(payableAccountId, paymentMethodId, new BigDecimal("50.00"), BigDecimal.ZERO, BigDecimal.ZERO);

        assertNotNull(receivableMovement.id);
        assertEquals("I", receivableMovement.fluxAcronym);
        // totalValue = paidValue (100) + interest (2) - discount (5) = 97
        assertEquals(0, new BigDecimal("97.00").compareTo(receivableMovement.value));

        assertNotNull(payableMovement.id);
        assertEquals("O", payableMovement.fluxAcronym);
        assertEquals(0, new BigDecimal("50.00").compareTo(payableMovement.value));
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
    CashMovement executeFullFlow(
            Long financialAccountId,
            Long paymentMethodId,
            BigDecimal paidValue,
            BigDecimal discountValue,
            BigDecimal interestValue
    ) {
        FinancialAccount account = FinancialAccount.findById(financialAccountId);
        PaymentMethod paymentMethod = PaymentMethod.getByIdOrThrow(paymentMethodId);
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

        return cashMovementService.createCashMovement(cashProcess, account);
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
