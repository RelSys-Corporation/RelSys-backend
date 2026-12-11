package com.testsupport;

import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.util.Map;

import static io.restassured.RestAssured.given;

/**
 * Helper for authenticating test users against /auth/login and extracting the Bearer cookie.
 */
public final class AuthTestHelper {
    private AuthTestHelper() {}

    public static String loginAndGetBearerCookie(String userName, String userPassword, Long companyId) {
        Response response = given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "userName", userName,
                        "userPassword", userPassword,
                        "companyId", companyId
                ))
                .when()
                .post("/auth/login");

        response.then().statusCode(200);
        String cookie = response.getCookie("Bearer");
        if (cookie == null || cookie.isBlank()) {
            throw new IllegalStateException("Expected Bearer cookie on successful /auth/login");
        }
        return cookie;
    }
}
