package com.domain.commercial.sale;

import com.domain.financial.paymentMethod.PaymentMethod;
import com.domain.crm.person.subtype.Client;
import com.domain.commercial.sale.constant.saleStatus.SaleStatus;
import com.domain.shared.BaseEntityCompany;
import com.domain.system.documentOrigin.DocumentOrigin;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "SALE", schema = "COMMERCIAL")
public class Sale extends BaseEntityCompany {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "CLIENT_ID")
    public Client client;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PAYMENT_METHOD_ID", nullable = false)
    public PaymentMethod paymentMethod;

    @Column(name = "DISCOUNT_PERCENTAGE", scale = 5, precision = 2, nullable = false)
    public BigDecimal discountPercentage;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SALE_STATUS_ID", nullable = false)
    public SaleStatus saleStatus;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DOCUMENT_ORIGIN_ID", nullable = false)
    public DocumentOrigin documentOrigin;

    protected Sale() {}

    private Sale(
            Client client,
            PaymentMethod paymentMethod,
            BigDecimal discountPercentage,
            SaleStatus saleStatus,
            DocumentOrigin documentOrigin
    ) {
        if (paymentMethod == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PAYMENT_METHOD));

        if (saleStatus == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.SALE, Message.Property.STATUS));

        if (documentOrigin == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.DOCUMENT_ORIGIN));

        this.client = client;
        this.paymentMethod = paymentMethod;
        this.discountPercentage = (discountPercentage == null ? BigDecimal.ZERO : discountPercentage);
        this.saleStatus = saleStatus;
        this.documentOrigin = documentOrigin;
    }

    public static Sale create(
            Client client,
            PaymentMethod paymentMethod,
            BigDecimal discountPercentage,
            SaleStatus saleStatus,
            DocumentOrigin documentOrigin
    ) {
        Sale sale = new Sale(
                client,
                paymentMethod,
                discountPercentage,
                saleStatus,
                documentOrigin
        );
        sale.persist();

        return sale;
    }
}
