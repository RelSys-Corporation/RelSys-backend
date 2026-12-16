package com.domain.shared;

import com.domain.commercial.product.Product;
import com.domain.commercial.productBatch.ProductBatch;
import com.domain.commercial.sale.Sale;
import com.domain.commercial.sale.productSale.ProductSale;
import com.domain.financial.cashMovement.CashMovement;
import com.domain.financial.cashProcess.CashProcess;
import com.domain.financial.cashProcess.CashProcessItem;
import com.domain.financial.financialAccount.FinancialAccount;
import com.domain.financial.financialTitle.FinancialTitle;
import com.domain.financial.financialTitle.FinancialTitleBatch;
import com.domain.financial.financialTitle.constants.FinancialTitleStatus;
import com.domain.financial.paymentMethod.PaymentMethod;
import com.domain.financial.treasuryAccount.TreasuryAccount;
import com.domain.stock.movementType.MovementType;
import com.domain.stock.productSaleBatch.ProductSaleBatch;
import com.domain.stock.stockMovement.StockMovement;
import com.domain.stock.warehouse.Warehouse;
import com.domain.stock.warehouseLocation.WarehouseLocation;
import com.domain.system.documentOrigin.DocumentOrigin;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import com.testsupport.MessageMockSupport;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

@Tag("unit")
class DomainInvariantsTest {

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "-0.001"})
    void stockMovementShouldRejectNonPositiveQuantity(String qty) {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(DomainException.class, () -> StockMovement.create(
                    mock(MovementType.class),
                    mock(Product.class),
                    mock(Warehouse.class),
                    mock(WarehouseLocation.class),
                    mock(DocumentOrigin.class),
                    mock(ProductBatch.class),
                    new BigDecimal(qty)
            ));
        }
    }

    @Test
    void stockMovementShouldRejectNullQuantity() {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(DomainException.class, () -> StockMovement.create(
                    mock(MovementType.class),
                    mock(Product.class),
                    mock(Warehouse.class),
                    mock(WarehouseLocation.class),
                    mock(DocumentOrigin.class),
                    mock(ProductBatch.class),
                    null
            ));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-5"})
    void productSaleAndProductSaleBatchShouldRejectNonPositiveQuantity(String qty) {
        BigDecimal quantity = new BigDecimal(qty);
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(DomainException.class, () -> ProductSale.create(
                    mock(Sale.class),
                    mock(Product.class),
                    quantity,
                    BigDecimal.ZERO
            ));
            assertThrows(DomainException.class, () -> ProductSaleBatch.create(
                    mock(ProductSale.class),
                    mock(ProductBatch.class),
                    quantity
            ));
        }
    }

    @Test
    void financialTitleShouldValidateRequiredFieldsAndPositiveValue() {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(DomainException.class, () -> FinancialTitle.create(
                    mock(FinancialAccount.class),
                    BigDecimal.ONE,
                    mock(FinancialTitleBatch.class),
                    mock(DocumentOrigin.class),
                    null,
                    mock(FinancialTitleStatus.class),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    LocalDateTime.now().plusDays(1),
                    null
            ));
            assertThrows(DomainException.class, () -> FinancialTitle.create(
                    mock(FinancialAccount.class),
                    BigDecimal.ONE,
                    mock(FinancialTitleBatch.class),
                    mock(DocumentOrigin.class),
                    null,
                    mock(FinancialTitleStatus.class),
                    new BigDecimal("100.00"),
                    new BigDecimal("-1.00"),
                    LocalDateTime.now().plusDays(1),
                    null
            ));
            assertThrows(DomainException.class, () -> FinancialTitle.create(
                    mock(FinancialAccount.class),
                    BigDecimal.ONE,
                    mock(FinancialTitleBatch.class),
                    mock(DocumentOrigin.class),
                    null,
                    mock(FinancialTitleStatus.class),
                    new BigDecimal("100.00"),
                    BigDecimal.ZERO,
                    null,
                    null
            ));
        }
    }

    @Test
    void cashProcessItemShouldRejectInvalidPaidDiscountAndInterestValues() {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(DomainException.class, () -> CashProcessItem.create(
                    mock(CashProcess.class),
                    mock(FinancialTitle.class),
                    BigDecimal.ONE,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO
            ));
            assertThrows(DomainException.class, () -> CashProcessItem.create(
                    mock(CashProcess.class),
                    mock(FinancialTitle.class),
                    BigDecimal.ONE,
                    new BigDecimal("10.00"),
                    new BigDecimal("-1.00"),
                    BigDecimal.ZERO
            ));
            assertThrows(DomainException.class, () -> CashProcessItem.create(
                    mock(CashProcess.class),
                    mock(FinancialTitle.class),
                    BigDecimal.ONE,
                    new BigDecimal("10.00"),
                    BigDecimal.ZERO,
                    new BigDecimal("-0.50")
            ));
            // discountValue > paidValue + interestValue
            assertThrows(DomainException.class, () -> CashProcessItem.create(
                    mock(CashProcess.class),
                    mock(FinancialTitle.class),
                    BigDecimal.ONE,
                    new BigDecimal("10.00"),
                    new BigDecimal("12.00"),
                    new BigDecimal("1.00")
            ));
        }
    }

    @Test
    void cashProcessAndCashMovementShouldRejectInvalidTotalsAndFlux() {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(DomainException.class, () -> CashProcess.create(
                    mock(PaymentMethod.class),
                    BigDecimal.ZERO,
                    LocalDateTime.now()
            ));
            assertThrows(DomainException.class, () -> CashMovement.create(
                    mock(CashProcess.class),
                    null,
                    "I",
                    new BigDecimal("10.00"),
                    LocalDateTime.now()
            ));
            assertThrows(DomainException.class, () -> CashMovement.create(
                    mock(CashProcess.class),
                    mock(TreasuryAccount.class),
                    "X",
                    new BigDecimal("10.00"),
                    LocalDateTime.now()
            ));
            assertThrows(DomainException.class, () -> CashMovement.create(
                    mock(CashProcess.class),
                    mock(TreasuryAccount.class),
                    "I",
                    BigDecimal.ZERO,
                    LocalDateTime.now()
            ));
        }
    }

    @Test
    void treasuryAccountShouldRejectBlankOrNullName() {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(DomainException.class, () -> TreasuryAccount.create(null));
            assertThrows(DomainException.class, () -> TreasuryAccount.create("   "));
        }
    }
}
