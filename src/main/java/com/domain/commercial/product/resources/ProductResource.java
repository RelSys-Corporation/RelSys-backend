package com.domain.commercial.product.resources;

import com.domain.auth.permissions.Authorities;
import com.domain.commercial.product.Product;
import com.domain.commercial.productBatch.ProductBatch;
import com.domain.commercial.productBatch.dtos.ProductBatchReceiveInputDto;
import com.domain.commercial.productBatch.dtos.ProductBatchReceiveOutputDto;
import com.domain.commercial.productBatch.mappers.ProductBatchDtoMapper;
import com.domain.commercial.productBatch.services.ProductBatchService;
import com.domain.commercial.product.dtos.ProductInputDto;
import com.domain.commercial.product.dtos.ProductOutputDto;
import com.domain.commercial.product.mappers.ProductDtoMapper;
import com.domain.commercial.product.suppliers.productSupplier.services.ProductSupplierService;
import com.domain.shared.valueObjects.barcode.Barcode;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.net.URI;
import java.util.List;

@Path("/product")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
public class ProductResource {
    @Inject
    ProductBatchService productBatchService;

    @GET
    @RolesAllowed(Authorities.GET_PRODUCT)
    public Response getAllProducts() {
        List<ProductOutputDto> productOutputDtos = Product.<Product>listAll().stream()
                .map(ProductDtoMapper::toDto)
                .toList();

        return Response.ok(productOutputDtos).build();
    }

    @GET
    @Path("/barcode")
    @RolesAllowed(Authorities.GET_PRODUCT_BARCODE)
    public Response getProductByBarcode(@QueryParam("barcode") String barcode) {
        Product product = Product.getProductByBarcode(new Barcode(barcode));
        ProductOutputDto productOutputDto = ProductDtoMapper.toDto(product);

        return Response.ok(product).build();
    }

    @POST
    @Transactional
    @RolesAllowed(Authorities.POST_PRODUCT)
    public Response createProduct(ProductInputDto dto) {
        Product product = ProductSupplierService.createProduct(
                dto.name(),
                dto.price(),
                dto.barcode(),
                dto.supplierId()
        );

        ProductOutputDto productDto = ProductDtoMapper.toDto(product);

        URI uri = URI.create("/product/" + productDto.id());

        return Response
                .created(uri)
                .entity(productDto)
                .build();
    }

    @POST
    @Path("/receive")
    @Transactional
    @RolesAllowed(Authorities.POST_PRODUCT_BATCH)
    public Response createProductBatch(ProductBatchReceiveInputDto dto) {
        ProductBatch productBatch = productBatchService.createProductBatch(
                dto.productId(),
                dto.supplierId(),
                dto.purchasePrice(),
                dto.quantity(),
                dto.warehouseId(),
                dto.warehouseLocationId(),
                dto.expirationDate()
        );

        ProductBatchReceiveOutputDto productBatchDto = ProductBatchDtoMapper.toDto(productBatch);

        URI uri = URI.create("/productBatch/" + productBatchDto.id());

        return Response
                .created(uri)
                .entity(productBatchDto)
                .build();
    }
}
