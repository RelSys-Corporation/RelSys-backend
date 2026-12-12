package com.domain.stock.stockMovement.services;

import com.domain.commercial.product.Product;
import com.domain.commercial.productBatch.ProductBatch;
import com.domain.stock.movementType.MovementType;
import com.domain.stock.stockMovement.StockMovement;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import com.testsupport.MessageMockSupport;
import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;

@Tag("unit")
class StockMovementServiceUnitTest {

    private final StockMovementService service = new StockMovementService();

    private static MovementType movementType(String fluxAcronym) {
        MovementType type = new MovementType() {};
        type.fluxAcronym = fluxAcronym;
        return type;
    }

    private static StockMovement movement(String fluxAcronym, String quantity) {
        StockMovement movement = new StockMovement() {};
        movement.movementType = movementType(fluxAcronym);
        movement.quantity = new BigDecimal(quantity);
        return movement;
    }

    private static ProductBatch batch(Long id) {
        ProductBatch batch = new ProductBatch() {};
        batch.id = id;
        return batch;
    }

    private static Product product(Long id) {
        Product product = new Product() {};
        product.id = id;
        return product;
    }

    @Test
    void shouldCalculateAvailableQuantityByBatchSubtractingOutputsFromInputs() {
        ProductBatch batch = batch(10L);
        List<StockMovement> movements = List.of(
                movement("I", "15.500"),
                movement("I", "4.500"),
                movement("O", "7.250"),
                movement("T", "99.000")
        );

        try (MockedStatic<PanacheEntityBase> panacheMock = Mockito.mockStatic(PanacheEntityBase.class)) {
            panacheMock.when(() -> PanacheEntityBase.list(eq("productBatch.id = ?1"), eq(10L)))
                    .thenReturn((List) movements);

            BigDecimal available = service.getAvailableQuantityByBatch(batch);

            assertEquals(0, new BigDecimal("12.750").compareTo(available));
        }
    }

    @Test
    void shouldReturnZeroWhenBatchHasNoMovements() {
        ProductBatch batch = batch(11L);

        try (MockedStatic<PanacheEntityBase> panacheMock = Mockito.mockStatic(PanacheEntityBase.class)) {
            panacheMock.when(() -> PanacheEntityBase.list(eq("productBatch.id = ?1"), eq(11L)))
                    .thenReturn(List.of());

            BigDecimal available = service.getAvailableQuantityByBatch(batch);

            assertEquals(0, BigDecimal.ZERO.compareTo(available));
        }
    }

    @Test
    void shouldAggregateAvailableQuantityAcrossAllProductBatches() {
        Product product = product(5L);
        ProductBatch batch1 = batch(101L);
        ProductBatch batch2 = batch(102L);
        ProductBatch batch3 = batch(103L);

        try (MockedStatic<PanacheEntityBase> panacheMock = Mockito.mockStatic(PanacheEntityBase.class)) {
            panacheMock.when(() -> PanacheEntityBase.list(eq("productSupplier.product.id = ?1"), eq(5L)))
                    .thenReturn((List) List.of(batch1, batch2, batch3));

            panacheMock.when(() -> PanacheEntityBase.list(eq("productBatch.id = ?1"), eq(101L)))
                    .thenReturn((List) List.of(movement("I", "10"), movement("O", "4")));
            panacheMock.when(() -> PanacheEntityBase.list(eq("productBatch.id = ?1"), eq(102L)))
                    .thenReturn((List) List.of(movement("I", "5"), movement("O", "5")));
            panacheMock.when(() -> PanacheEntityBase.list(eq("productBatch.id = ?1"), eq(103L)))
                    .thenReturn((List) List.of(movement("I", "3.5")));

            BigDecimal total = service.getAvailableQuantityByProduct(product);

            assertEquals(0, new BigDecimal("9.5").compareTo(total));
        }
    }

    @Test
    void shouldThrowDomainExceptionWhenBatchOrProductIsNull() {
        try (MockedStatic<Message> ignored = MessageMockSupport.mockMessageFormat()) {
            assertThrows(DomainException.class, () -> service.getAvailableQuantityByBatch(null));
            assertThrows(DomainException.class, () -> service.getAvailableQuantityByProduct(null));
        }
    }
}
