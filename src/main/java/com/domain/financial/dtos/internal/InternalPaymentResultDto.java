package com.domain.financial.dtos.internal;

import com.domain.financial.cashMovement.CashMovement;
import com.domain.financial.cashProcess.CashProcess;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleResultDto;

public record InternalPaymentResultDto(
        InternalFinancialTitleResultDto titleResult,
        CashProcess cashProcess,
        CashMovement cashMovement
) {
}
