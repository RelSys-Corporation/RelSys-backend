package com.domain.commercial.sale.dtos;

import com.domain.system.message.Message;
import com.infrastructure.annotations.RequiredField;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record SaleInstallmentInputDto(
        BigDecimal installmentNumber,
        @RequiredField(entity = Message.Entity.PAYMENT, property = Message.Property.VALUE)
        BigDecimal value,
        @RequiredField(entity = Message.Entity.EXPIRATION_DATE)
        LocalDateTime expirationDate
) {
}
