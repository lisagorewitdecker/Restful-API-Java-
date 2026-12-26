package com.example.demo.controller;

import com.example.demo.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "JWT_SECRET=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "spring.security.user.name=test-user",
        "spring.security.user.password=test-password",
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
                + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration"
})
class ErrorResponseSecurityTest {

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @MockitoBean
    private ProductRepository productRepository;

    @Test
    void invalidProductWithBearerTokenReturnsBadRequest() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/products"))
                .header("Authorization", "Bearer " + loginAndGetToken())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"name\":\"\",\"price\":0}")));

        assertEquals(400, response.statusCode());
    }

    @Test
    void malformedJsonWithBearerTokenReturnsBadRequest() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/products"))
                .header("Authorization", "Bearer " + loginAndGetToken())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{bad")));

        assertEquals(400, response.statusCode());
    }

    @Test
    void nonNumericIdWithBasicAuthenticationReturnsBadRequest() throws Exception {
        String credentials = Base64.getEncoder()
                .encodeToString("test-user:test-password".getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/products/abc"))
                .header("Authorization", "Basic " + credentials)
                .GET());

        assertEquals(400, response.statusCode());
    }

    @Test
    void unauthenticatedRequestStillReturnsUnauthorized() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/products")).GET());

        assertEquals(401, response.statusCode());
    }

    @Test
    void unauthenticatedRootRequestServesLoginPage() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/")).GET());

        assertEquals(200, response.statusCode());
        assertFalse(response.headers().firstValue("Location").isPresent());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("text/html"));
        assertTrue(response.body().contains("Sign in"));
        assertTrue(response.body().contains("username"));
    }

    @Test
    void frontendAssetsAreAvailableWithoutAuthentication() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/app.js")).GET());

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("/api/auth/login"));
    }

    @Test
    void unauthenticatedApiInformationRequiresAuthentication() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api")).GET());

        assertEquals(401, response.statusCode());
    }

    @Test
    void authenticatedApiInformationListsAvailableEndpoints() throws Exception {
        String credentials = Base64.getEncoder()
                .encodeToString("test-user:test-password".getBytes(StandardCharsets.UTF_8));
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api"))
                .header("Authorization", "Basic " + credentials)
                .GET());

        assertEquals(200, response.statusCode());
        assertFalse(response.headers().firstValue("Location").isPresent());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(response.body().contains("/api/auth/login"));
        assertTrue(response.body().contains("/api/products"));
        assertTrue(response.body().contains("/api/products/{id}"));
    }

    private String loginAndGetToken() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(uri("/api/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "{\"username\":\"test-user\",\"password\":\"test-password\"}")));
        assertEquals(200, response.statusCode());
        return response.body().replaceAll(".*\"accessToken\"\\s*:\\s*\"([^\"]+)\".*", "$1");
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }
}
