package com.domain.commercial.productBatch;

import com.domain.commercial.product.suppliers.productSupplier.ProductSupplier;
import com.domain.shared.BaseEntityCompany;
import com.domain.system.documentOrigin.DocumentOrigin;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "PRODUCT_BATCH", schema = "COMMERCIAL")
public class ProductBatch extends BaseEntityCompany {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PRODUCT_SUPPLIER_ID", nullable = false)
    public ProductSupplier productSupplier;

    @Column(name = "PURCHASE_PRICE", scale = 15, precision = 3, nullable = false)
    public BigDecimal purchasePrice;

    @Column(name = "EXPIRATION_DATE")
    public LocalDateTime expirationDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DOCUMENT_ORIGIN_ID", nullable = false)
    public DocumentOrigin documentOrigin;

    protected ProductBatch() {}

    private ProductBatch(
            ProductSupplier productSupplier,
            BigDecimal purchasePrice,
            LocalDateTime expirationDate,
            DocumentOrigin documentOrigin) {
        if (productSupplier == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PRODUCT_SUPPLIER));

        if (purchasePrice == null || purchasePrice.compareTo(BigDecimal.ZERO) < 0)
            throw new DomainException(Message.format(Message.Type.SHOULD_HAVE, Message.Entity.PRODUCT_BATCH, Message.Property.PRICE, "maior ou igual a 0"));

        if (documentOrigin == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.DOCUMENT_ORIGIN));

        this.productSupplier = productSupplier;
        this.purchasePrice = purchasePrice;
        this.expirationDate = expirationDate;
        this.documentOrigin = documentOrigin;
    }

    public static ProductBatch create(
            ProductSupplier productSupplier,
            BigDecimal purchasePrice,
            LocalDateTime expirationDate,
            DocumentOrigin documentOrigin) {
        ProductBatch productBatch = new ProductBatch(
                productSupplier,
                purchasePrice,
                expirationDate,
                documentOrigin
        );

        productBatch.persist();

        return productBatch;
    }
}