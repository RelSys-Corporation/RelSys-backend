package com.domain.stock.stockMovement.dtos;

import com.domain.commercial.productBatch.ProductBatch;
import io.quarkus.runtime.annotations.RegisterForReflection;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RegisterForReflection
public record ProductBatchStockOutputDto(
        Long batchId,
        Long productId,
        Long supplierId,
        String supplierName,
        BigDecimal purchasePrice,
        LocalDateTime expirationDate,
        BigDecimal availableQuantity
) {
    public static ProductBatchStockOutputDto from(ProductBatch entity, BigDecimal availableQuantity) {
        return new ProductBatchStockOutputDto(
                entity.id,
                entity.productSupplier.product.id,
                entity.productSupplier.supplier.id,
                entity.productSupplier.supplier.person.name,
                entity.purchasePrice,
                entity.expirationDate,
                availableQuantity
        );
    }
}
