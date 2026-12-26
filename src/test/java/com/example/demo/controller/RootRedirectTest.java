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

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "JWT_SECRET=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "spring.security.user.name=test-user",
        "spring.security.user.password=test-password",
        "spring.autoconfigure.exclude="
                + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration,"
                + "org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration,"
                + "org.springframework.boot.data.jpa.autoconfigure.DataJpaRepositoriesAutoConfiguration"
})
class RootRedirectTest {

    private final HttpClient httpClient = HttpClient.newHttpClient();

    @LocalServerPort
    private int port;

    @MockitoBean
    private ProductRepository productRepository;

    @Test
    void unauthenticatedRootRequestRedirectsToProductsWhichStillRequiresAuthentication() throws Exception {
        URI rootUri = URI.create("http://localhost:" + port + "/");
        HttpResponse<String> rootResponse = send(HttpRequest.newBuilder(rootUri).GET());

        assertEquals(302, rootResponse.statusCode());
        URI location = rootUri.resolve(rootResponse.headers().firstValue("Location").orElseThrow());
        assertEquals("/api/products", location.getPath());

        HttpResponse<String> productsResponse = send(HttpRequest.newBuilder(location).GET());
        assertEquals(401, productsResponse.statusCode());
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}