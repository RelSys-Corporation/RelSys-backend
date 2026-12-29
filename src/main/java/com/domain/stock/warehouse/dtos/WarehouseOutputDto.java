package com.domain.stock.warehouse.dtos;

import com.domain.stock.warehouse.Warehouse;
import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record WarehouseOutputDto(
        Long id,
        String name
) {
    public static WarehouseOutputDto from(Warehouse entity) {
        return new WarehouseOutputDto(
                entity.id,
                entity.name
        );
    }
}
