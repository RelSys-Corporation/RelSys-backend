package com.domain.financial.financialTitle.dtos.internal;

import com.domain.accounting.ledgerAccount.LedgerAccount;
import com.domain.financial.financialTitle.constants.FinancialTitleStatus;
import com.domain.crm.person.Person;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record InternalFinancialTitleDto(
        LedgerAccount ledgerAccount,
        BigDecimal financialTitleInstallment,
        Person person,
        FinancialTitleStatus financialTitleStatus,
        BigDecimal value,
        BigDecimal paidValue,
        LocalDateTime expirationDate,
        LocalDateTime fullPayDate
) {
}