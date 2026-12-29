package com.domain.financial.dtos.internal;

import com.domain.accounting.ledgerAccount.LedgerAccount;
import com.domain.crm.person.Person;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleOriginDto;
import com.domain.financial.paymentMethod.PaymentMethod;
import com.domain.financial.treasuryAccount.TreasuryAccount;

import java.math.BigDecimal;
import java.util.List;

public record InternalPaymentInputDto(
        LedgerAccount ledgerAccount,
        TreasuryAccount treasuryAccount,
        Person person,
        PaymentMethod paymentMethod,
        InternalFinancialTitleOriginDto originDto,
        BigDecimal totalValue,
        List<InternalPaymentInstallmentDto> installments
) {
}
