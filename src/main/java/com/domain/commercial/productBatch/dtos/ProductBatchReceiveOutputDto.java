package com.domain.commercial.productBatch.dtos;

import com.domain.commercial.productBatch.ProductBatch;
import io.quarkus.runtime.annotations.RegisterForReflection;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@RegisterForReflection
public record ProductBatchReceiveOutputDto(
        Long id,
        Long productId,
        BigDecimal purchasePrice,
        LocalDateTime expirationDate
) {
    public static ProductBatchReceiveOutputDto from(ProductBatch entity) {
        return new ProductBatchReceiveOutputDto(
                entity.id,
                entity.productSupplier.product.id,
                entity.purchasePrice,
                entity.expirationDate
        );
    }
}
