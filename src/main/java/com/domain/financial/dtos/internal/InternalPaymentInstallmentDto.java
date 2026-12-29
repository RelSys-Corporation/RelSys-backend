package com.domain.financial.dtos.internal;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InternalPaymentInstallmentDto(
        BigDecimal installmentNumber,
        BigDecimal value,
        LocalDateTime expirationDate
) {
}
