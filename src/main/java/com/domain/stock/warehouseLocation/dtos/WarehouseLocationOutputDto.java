package com.domain.stock.warehouseLocation.dtos;

import com.domain.stock.warehouseLocation.WarehouseLocation;
import io.quarkus.runtime.annotations.RegisterForReflection;

@RegisterForReflection
public record WarehouseLocationOutputDto(
        Long id,
        Long warehouseId,
        String street,
        String rack,
        String level,
        String position,
        boolean active
) {
    public static WarehouseLocationOutputDto from(WarehouseLocation entity) {
        return new WarehouseLocationOutputDto(
                entity.id,
                entity.warehouse.id,
                entity.street,
                entity.rack,
                entity.level,
                entity.position,
                entity.active
        );
    }
}
