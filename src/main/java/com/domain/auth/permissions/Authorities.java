package com.domain.auth.permissions;

import java.util.Set;

public final class Authorities {
    private Authorities() {}

    public static final String METHOD_GET = "GET";
    public static final String METHOD_GET_ID = "GET_ID";
    public static final String METHOD_POST = "POST";
    public static final String METHOD_PUT = "PUT";

    public static final String ENTITY_COMPANY = "COMPANY";
    public static final String ENTITY_PERSON = "PERSON";
    public static final String ENTITY_PERSON_ROLE = "PERSON_ROLE";
    public static final String ENTITY_PRODUCT = "PRODUCT";
    public static final String ENTITY_PRODUCT_BARCODE = "PRODUCT_BARCODE";
    public static final String ENTITY_PRODUCT_BATCH = "PRODUCT_BATCH";
    public static final String ENTITY_ROLE = "ROLE";
    public static final String ENTITY_ROLE_PERMISSION = "ROLE_PERMISSION";
    public static final String ENTITY_SALE = "SALE";
    public static final String ENTITY_STOCK = "STOCK";
    public static final String ENTITY_USER = "USER";
    public static final String ENTITY_USER_COMPANIES = "USER_COMPANIES";
    public static final String ENTITY_WAREHOUSE = "WAREHOUSE";
    public static final String ENTITY_WAREHOUSE_LOCATION = "WAREHOUSE_LOCATION";

    public static final String GET_PRODUCT = METHOD_GET + "-" + ENTITY_PRODUCT;
    public static final String GET_PRODUCT_BARCODE = METHOD_GET + "-" + ENTITY_PRODUCT_BARCODE;
    public static final String POST_PRODUCT = METHOD_POST + "-" + ENTITY_PRODUCT;
    public static final String POST_PRODUCT_BATCH = METHOD_POST + "-" + ENTITY_PRODUCT_BATCH;

    public static final String POST_SALE = METHOD_POST + "-" + ENTITY_SALE;

    public static final String GET_USER = METHOD_GET + "-" + ENTITY_USER;
    public static final String POST_USER = METHOD_POST + "-" + ENTITY_USER;
    public static final String PUT_USER_COMPANIES = METHOD_PUT + "-" + ENTITY_USER_COMPANIES;

    public static final String POST_COMPANY = METHOD_POST + "-" + ENTITY_COMPANY;

    public static final String POST_ROLE = METHOD_POST + "-" + ENTITY_ROLE;
    public static final String GET_ROLE = METHOD_GET + "-" + ENTITY_ROLE;
    public static final String GET_ID_ROLE = METHOD_GET_ID + "-" + ENTITY_ROLE;
    public static final String PUT_ROLE_PERMISSION = METHOD_PUT + "-" + ENTITY_ROLE_PERMISSION;

    public static final String POST_PERSON = METHOD_POST + "-" + ENTITY_PERSON;
    public static final String PUT_PERSON_ROLE = METHOD_PUT + "-" + ENTITY_PERSON_ROLE;

    public static final String POST_WAREHOUSE = METHOD_POST + "-" + ENTITY_WAREHOUSE;
    public static final String GET_WAREHOUSE = METHOD_GET + "-" + ENTITY_WAREHOUSE;
    public static final String POST_WAREHOUSE_LOCATION = METHOD_POST + "-" + ENTITY_WAREHOUSE_LOCATION;
    public static final String GET_WAREHOUSE_LOCATION = METHOD_GET + "-" + ENTITY_WAREHOUSE_LOCATION;

    public static final String GET_STOCK = METHOD_GET + "-" + ENTITY_STOCK;

    public static final Set<String> METHODS = Set.of(
            METHOD_GET,
            METHOD_GET_ID,
            METHOD_POST,
            METHOD_PUT
    );

    public static final Set<String> ALL = Set.of(
            GET_PRODUCT,
            GET_PRODUCT_BARCODE,
            POST_PRODUCT,
            POST_PRODUCT_BATCH,
            POST_SALE,
            GET_USER,
            POST_USER,
            PUT_USER_COMPANIES,
            POST_COMPANY,
            POST_ROLE,
            GET_ROLE,
            GET_ID_ROLE,
            PUT_ROLE_PERMISSION,
            POST_PERSON,
            PUT_PERSON_ROLE,
            POST_WAREHOUSE,
            GET_WAREHOUSE,
            POST_WAREHOUSE_LOCATION,
            GET_WAREHOUSE_LOCATION,
            GET_STOCK
    );

    public static String of(String method, String entity) {
        return method + "-" + entity;
    }
}
