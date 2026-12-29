package com.domain.financial.services;

import com.domain.accounting.ledgerAccount.LedgerAccount;
import com.domain.crm.person.Person;
import com.domain.financial.cashMovement.CashMovement;
import com.domain.financial.cashMovement.services.CashMovementService;
import com.domain.financial.cashProcess.CashProcess;
import com.domain.financial.cashProcess.dtos.internal.InternalCashProcessItemDto;
import com.domain.financial.cashProcess.services.CashProcessService;
import com.domain.financial.dtos.internal.InternalPaymentInputDto;
import com.domain.financial.dtos.internal.InternalPaymentInstallmentDto;
import com.domain.financial.dtos.internal.InternalPaymentResultDto;
import com.domain.financial.financialTitle.constants.FinancialTitleStatus;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleDto;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleOriginDto;
import com.domain.financial.financialTitle.dtos.internal.InternalFinancialTitleResultDto;
import com.domain.financial.financialTitle.services.FinancialTitleService;
import com.domain.financial.paymentMethod.PaymentMethod;
import com.domain.financial.paymentMethod.constants.PaymentMethodType;
import com.domain.financial.treasuryAccount.TreasuryAccount;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@ApplicationScoped
public class FinancialService {
    @Inject
    FinancialTitleService financialTitleService;

    @Inject
    CashProcessService cashProcessService;

    @Inject
    CashMovementService cashMovementService;

    public InternalPaymentResultDto processPayment(InternalPaymentInputDto input) {
        if (input == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PAYMENT, Message.Property.DATA));

        if (input.paymentMethod() == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PAYMENT_METHOD));

        if (input.paymentMethod().paymentMethodType == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PAYMENT_METHOD, Message.Property.TYPE));

        PaymentMethodType.Type paymentType = input.paymentMethod().paymentMethodType.toType();

        return switch (paymentType) {
            case SINGLE -> processSinglePayment(input);
            case DEFERRED -> processDeferredPayment(input);
        };
    }

    public InternalPaymentResultDto processSinglePayment(InternalPaymentInputDto input) {
        LedgerAccount ledgerAccount = input.ledgerAccount();
        PaymentMethod paymentMethod = input.paymentMethod();
        BigDecimal value = input.totalValue();

        if (ledgerAccount == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.LEDGER_ACCOUNT));

        List<InternalFinancialTitleDto> titleDtos = List.of(new InternalFinancialTitleDto(
                ledgerAccount,
                BigDecimal.ZERO,
                input.person(),
                FinancialTitleStatus.of(FinancialTitleStatus.Type.PENDING),
                value,
                BigDecimal.ZERO,
                LocalDateTime.now().plusHours(3),
                null
        ));

        InternalFinancialTitleResultDto financialTitleResult = financialTitleService.createFinancialTitle(
                titleDtos,
                input.originDto()
        );

        InternalCashProcessItemDto itemDto = new InternalCashProcessItemDto(
                financialTitleResult.financialTitle().getFirst(),
                BigDecimal.ZERO,
                value,
                BigDecimal.ZERO,
                BigDecimal.ZERO
        );

        CashProcess cashProcess = cashProcessService.createCashProcess(
                paymentMethod,
                List.of(itemDto)
        );

        TreasuryAccount targetTreasuryAccount = input.treasuryAccount() != null
                ? input.treasuryAccount()
                : paymentMethod.treasuryAccount;

        CashMovement cashMovement = cashMovementService.createCashMovement(
                cashProcess,
                targetTreasuryAccount,
                (ledgerAccount.fluxAcronym.equals("R") ? "I" : "O")
        );

        return new InternalPaymentResultDto(financialTitleResult, cashProcess, cashMovement);
    }

    public InternalPaymentResultDto processDeferredPayment(InternalPaymentInputDto input) {
        LedgerAccount ledgerAccount = input.ledgerAccount();

        if (ledgerAccount == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.LEDGER_ACCOUNT));

        List<InternalPaymentInstallmentDto> installments = input.installments();
        if (installments == null || installments.isEmpty())
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PAYMENT, Message.Property.DATA));

        FinancialTitleStatus pendingStatus = FinancialTitleStatus.of(FinancialTitleStatus.Type.PENDING);
        List<InternalFinancialTitleDto> titleDtos = new ArrayList<>();
        Set<BigDecimal> usedInstallmentNumbers = new HashSet<>();
        BigDecimal sumValues = BigDecimal.ZERO;

        for (int i = 0; i < installments.size(); i++) {
            InternalPaymentInstallmentDto installment = installments.get(i);
            if (installment == null)
                throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PAYMENT, Message.Property.DATA));

            BigDecimal installmentNumber = installment.installmentNumber() != null
                    ? installment.installmentNumber()
                    : BigDecimal.valueOf(i + 1L);

            if (installmentNumber.compareTo(BigDecimal.ZERO) <= 0 || !usedInstallmentNumbers.add(installmentNumber))
                throw new DomainException(Message.format(Message.Type.SHOULD_HAVE, Message.Entity.PAYMENT, Message.Property.AMOUNT, "parcelas válidas e únicas"));

            if (installment.value() == null || installment.value().compareTo(BigDecimal.ZERO) <= 0)
                throw new DomainException(Message.format(Message.Type.SHOULD_HAVE, Message.Entity.FINANCIAL_TITLE, Message.Property.VALUE, "maior que 0"));

            if (installment.expirationDate() == null)
                throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.EXPIRATION_DATE));

            sumValues = sumValues.add(installment.value());

            titleDtos.add(new InternalFinancialTitleDto(
                    ledgerAccount,
                    installmentNumber,
                    input.person(),
                    pendingStatus,
                    installment.value(),
                    BigDecimal.ZERO,
                    installment.expirationDate(),
                    null
            ));
        }

        if (input.totalValue() != null && sumValues.compareTo(input.totalValue()) != 0)
            throw new DomainException(Message.format(Message.Type.SHOULD_HAVE, Message.Entity.PAYMENT, Message.Property.VALUE, "soma das parcelas igual ao valor total"));

        InternalFinancialTitleResultDto financialTitleResult = financialTitleService.createFinancialTitle(
                titleDtos,
                input.originDto()
        );

        return new InternalPaymentResultDto(financialTitleResult, null, null);
    }

    public CashMovement simpleSaleFinancialProcess(
            LedgerAccount ledgerAccount,
            TreasuryAccount treasuryAccount,
            Person person,
            BigDecimal value,
            InternalFinancialTitleOriginDto originDto,
            PaymentMethod paymentMethod
    ) {
        InternalPaymentInputDto input = new InternalPaymentInputDto(
                ledgerAccount,
                treasuryAccount,
                person,
                paymentMethod,
                originDto,
                value,
                null
        );

        return processSinglePayment(input).cashMovement();
    }
}
