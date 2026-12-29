package com.domain.commercial.sale.dtos;

import com.domain.commercial.sale.Sale;
import io.quarkus.runtime.annotations.RegisterForReflection;

import java.time.LocalDateTime;

@RegisterForReflection
public record SaleOutputDto(
        Long id,
        String clientName,
        String paymentMethod,
        LocalDateTime timestamp
) {
    public static SaleOutputDto from(Sale sale) {
        return new SaleOutputDto(
                sale.id,
                sale.client != null ? sale.client.person.name : null,
                sale.paymentMethod.name,
                sale.createdAt
        );
    }
}
