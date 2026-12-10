package com.domain.stock.stockMovement;

import com.domain.commercial.product.Product;
import com.domain.shared.BaseEntityCompany;
import com.domain.stock.movementType.MovementType;
import com.domain.commercial.productBatch.ProductBatch;
import com.domain.stock.warehouse.Warehouse;
import com.domain.stock.warehouseLocation.WarehouseLocation;
import com.domain.system.documentOrigin.DocumentOrigin;
import com.domain.system.message.Message;
import com.infrastructure.exceptions.DomainException;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "STOCK_MOVEMENT", schema = "STOCK")
public class StockMovement extends BaseEntityCompany {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "MOVEMENT_TYPE_ID", nullable = false)
    public MovementType movementType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PRODUCT_ID", nullable = false)
    public Product product;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "WAREHOUSE_ID", nullable = false)
    public Warehouse warehouse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "WAREHOUSE_LOCATION_ID", nullable = false)
    public WarehouseLocation warehouseLocation;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "DOCUMENT_ORIGIN_ID", nullable = false)
    public DocumentOrigin documentOrigin;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "PRODUCT_BATCH_ID")
    public ProductBatch productBatch;

    @Column(name = "QUANTITY", scale = 15, precision = 3, nullable = false)
    public BigDecimal quantity;

    @Column(name = "MOVEMENT_DATE", nullable = false)
    public LocalDateTime movementDate;

    protected StockMovement() {}

    private StockMovement(
            MovementType movementType,
            Product product,
            Warehouse warehouse,
            WarehouseLocation warehouseLocation,
            DocumentOrigin documentOrigin,
            ProductBatch productBatch,
            BigDecimal quantity) {
        if (movementType == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.STOCK_MOVEMENT, Message.Property.TYPE));

        if (product == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PRODUCT));

        if (warehouse == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.WAREHOUSE));

        if (warehouseLocation == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.WAREHOUSE_LOCATION));

        if (documentOrigin == null)
            throw new DomainException(Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.DOCUMENT_ORIGIN));

        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0)
            throw new DomainException(Message.format(Message.Type.SHOULD_HAVE, Message.Entity.STOCK_MOVEMENT, Message.Property.AMOUNT, "maior que 0"));

        this.movementType = movementType;
        this.product = product;
        this.warehouse = warehouse;
        this.warehouseLocation = warehouseLocation;
        this.documentOrigin = documentOrigin;
        this.productBatch = productBatch;
        this.quantity = quantity;
        this.movementDate = LocalDateTime.now();
    }

    public static StockMovement create(
            MovementType movementType,
            Product product,
            Warehouse warehouse,
            WarehouseLocation warehouseLocation,
            DocumentOrigin documentOrigin,
            ProductBatch productBatch,
            BigDecimal quantity) {
        StockMovement stockMovement = new StockMovement(
                movementType,
                product,
                warehouse,
                warehouseLocation,
                documentOrigin,
                productBatch,
                quantity
        );
        stockMovement.persist();

        return stockMovement;
    }
}