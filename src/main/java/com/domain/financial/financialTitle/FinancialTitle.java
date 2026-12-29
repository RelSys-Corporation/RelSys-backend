package com.domain.financial.financialTitle;

import com.domain.accounting.ledgerAccount.LedgerAccount;
import com.domain.financial.financialTitle.constants.FinancialTitleStatus;
import com.domain.crm.person.Person;
import com.domain.shared.BaseEntityCompany;
import com.domain.system.documentOrigin.DocumentOrigin;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "FINANCIAL_TITLE", schema = "FINANCIAL")
public class FinancialTitle extends BaseEntityCompany {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "LEDGER_ACCOUNT_ID", nullable = false)
    public LedgerAccount ledgerAccount;

    @Column(name = "INSTALLMENT", precision = 5)
    public BigDecimal installment;

    @ManyToOne
    @JoinColumn(name = "FINANCIAL_TITLE_BATCH_ID", nullable = false)
    public FinancialTitleBatch batch;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DOCUMENT_ORIGIN_ID", nullable = false)
    public DocumentOrigin documentOrigin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PERSON_ID")
    public Person person;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FINANCIAL_TITLE_STATUS_ID")
    public FinancialTitleStatus financialTitleStatus;

    @Column(name = "VALUE", precision = 15, scale = 3, nullable = false)
    public BigDecimal value;

    @Column(name = "PAID_VALUE", precision = 15, scale = 3, nullable = false)
    public BigDecimal paidValue;

    @Column(name = "EXPIRATION_DATE", nullable = false)
    public LocalDateTime expirationDate;

    @Column(name = "FULL_PAY_DATE")
    public LocalDateTime fullPayDate;

    protected FinancialTitle() {}

    private FinancialTitle(
            LedgerAccount ledgerAccount,
            BigDecimal financialTitleInstallment,
            FinancialTitleBatch batch,
            DocumentOrigin documentOrigin,
            Person person,
            FinancialTitleStatus financialTitleStatus,
            BigDecimal value,
            BigDecimal paidValue,
            LocalDateTime expirationDate,
            LocalDateTime fullPayDate
    ) {
        if (ledgerAccount == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.LEDGER_ACCOUNT));

        if (financialTitleStatus == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.FINANCIAL_TITLE, Message.Property.STATUS));

        if (batch == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.BATCH));

        if (documentOrigin == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.DOCUMENT_ORIGIN));

        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0)
            throw new DomainException(Message.format(Message.Type.SHOULD_HAVE, Message.Entity.FINANCIAL_TITLE, Message.Property.VALUE, "maior que 0"));

        if (paidValue == null || paidValue.compareTo(BigDecimal.ZERO) < 0)
            throw new DomainException(Message.format(Message.Type.SHOULD_HAVE, Message.Entity.PAYMENT, Message.Property.VALUE, "maior ou igual a 0"));

        if (expirationDate == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.EXPIRATION_DATE));

        this.ledgerAccount = ledgerAccount;
        this.installment = financialTitleInstallment;
        this.batch = batch;
        this.documentOrigin = documentOrigin;
        this.person = person;
        this.financialTitleStatus = financialTitleStatus;
        this.value = value;
        this.paidValue = paidValue;
        this.expirationDate = expirationDate;
        this.fullPayDate = fullPayDate;
    }

    public static FinancialTitle create(
            LedgerAccount ledgerAccount,
            BigDecimal financialTitleInstallment,
            FinancialTitleBatch batch,
            DocumentOrigin documentOrigin,
            Person person,
            FinancialTitleStatus financialTitleStatus,
            BigDecimal value,
            BigDecimal paidValue,
            LocalDateTime expirationDate,
            LocalDateTime fullPayDate
    ) {
        FinancialTitle financialTitle = new FinancialTitle(
                ledgerAccount,
                financialTitleInstallment,
                batch,
                documentOrigin,
                person,
                financialTitleStatus,
                value,
                paidValue,
                expirationDate,
                fullPayDate
        );
        financialTitle.persist();

        return financialTitle;
    }
}
