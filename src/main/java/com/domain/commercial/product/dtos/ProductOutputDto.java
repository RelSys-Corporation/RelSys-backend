package com.domain.commercial.product.dtos;

import com.domain.commercial.product.Product;
import io.quarkus.runtime.annotations.RegisterForReflection;

import java.math.BigDecimal;

@RegisterForReflection
public record ProductOutputDto(
        Long id,
        String name,
        BigDecimal price,
        String barcode
) {
    public static ProductOutputDto from(Product entity) {
        return new ProductOutputDto(
                entity.id,
                entity.name,
                entity.price,
                entity.barcode.value()
        );
    }
}
