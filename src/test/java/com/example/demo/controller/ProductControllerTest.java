package com.example.demo.controller;

import com.example.demo.model.Product;
import com.example.demo.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.CannotCreateTransactionException;

import java.net.ConnectException;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@WebMvcTest(value = ProductController.class, properties = {
        "JWT_SECRET=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "DB_URL=jdbc:postgresql://localhost:5432/test_db",
        "DB_USERNAME=test",
        "DB_PASSWORD=test"
})
@WithMockUser
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductRepository productRepository;

    @Test
    void createsProductWithValidRequest() throws Exception {
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product product = invocation.getArgument(0);
            product.setId(123L);
            return product;
        });

        mockMvc.perform(MockMvcRequestBuilders.post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Widget\",\"price\":12.5}"))
                .andExpect(MockMvcResultMatchers.status().isCreated())
                .andExpect(MockMvcResultMatchers.header().string("Location", "/api/products/123"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.name").value("Widget"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.price").value(12.5));
    }

    @Test
    void rejectsInvalidProductRequest() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"price\":0}"))
                .andExpect(MockMvcResultMatchers.status().isBadRequest());
    }

    @Test
    void returnsNotFoundForMissingProduct() throws Exception {
        when(productRepository.findById(404L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.get("/api/products/404"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    void listsProductsAsJson() throws Exception {
        when(productRepository.findAll()).thenReturn(List.of(new Product("Widget", 12.5)));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/products"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].name").value("Widget"))
                .andExpect(MockMvcResultMatchers.jsonPath("$[0].price").value(12.5));
    }

    @Test
    void returnsExistingProduct() throws Exception {
        Product product = new Product("Widget", 12.5);
        product.setId(123L);
        when(productRepository.findById(123L)).thenReturn(Optional.of(product));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/products/123"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(123))
                .andExpect(MockMvcResultMatchers.jsonPath("$.name").value("Widget"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.price").value(12.5));
    }

    @Test
    void updatesExistingProduct() throws Exception {
        Product product = new Product("Old name", 1.0);
        product.setId(123L);
        when(productRepository.findById(123L)).thenReturn(Optional.of(product));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.put("/api/products/123")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New name\",\"price\":25.5}"))
                .andExpect(MockMvcResultMatchers.status().isOk())
                .andExpect(MockMvcResultMatchers.jsonPath("$.id").value(123))
                .andExpect(MockMvcResultMatchers.jsonPath("$.name").value("New name"))
                .andExpect(MockMvcResultMatchers.jsonPath("$.price").value(25.5));
    }

    @Test
    void returnsNotFoundWhenUpdatingMissingProduct() throws Exception {
        when(productRepository.findById(404L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.put("/api/products/404")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Widget\",\"price\":12.5}"))
                .andExpect(MockMvcResultMatchers.status().isNotFound());
    }

    @Test
    void rejectsInvalidProductUpdate() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.put("/api/products/123")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"price\":0}"))
                .andExpect(MockMvcResultMatchers.status().isBadRequest());
    }

    @Test
    void deletesExistingProduct() throws Exception {
        when(productRepository.existsById(123L)).thenReturn(true);

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/products/123").with(csrf()))
                .andExpect(MockMvcResultMatchers.status().isNoContent());

        verify(productRepository).deleteById(123L);
    }

    @Test
    void returnsNotFoundWhenDeletingMissingProduct() throws Exception {
        when(productRepository.existsById(404L)).thenReturn(false);

        mockMvc.perform(MockMvcRequestBuilders.delete("/api/products/404").with(csrf()))
                .andExpect(MockMvcResultMatchers.status().isNotFound());

        verify(productRepository, never()).deleteById(404L);
    }

    @Test
    void rejectsProductNameLongerThanOneHundredCharacters() throws Exception {
        String longName = "a".repeat(101);

        mockMvc.perform(MockMvcRequestBuilders.post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + longName + "\",\"price\":1.0}"))
                .andExpect(MockMvcResultMatchers.status().isBadRequest());
    }

    @Test
    void rejectsProductWithoutPrice() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/api/products")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Widget\"}"))
                .andExpect(MockMvcResultMatchers.status().isBadRequest());
    }

    @Test
    void returnsServiceUnavailableWhenDatabaseCannotBeReached() throws Exception {
        when(productRepository.findAll()).thenThrow(new CannotCreateTransactionException(
                "Could not open JPA EntityManager for transaction", new ConnectException("Connection refused")));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/products"))
                .andExpect(MockMvcResultMatchers.status().isServiceUnavailable())
                .andExpect(MockMvcResultMatchers.content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(MockMvcResultMatchers.jsonPath("$.status").value(503))
                .andExpect(MockMvcResultMatchers.jsonPath("$.detail").value(DatabaseUnavailableHandler.DETAIL));
    }

    @Test
    void returnsServiceUnavailableWhenDatabaseConnectionIsClosed() throws Exception {
        when(productRepository.findById(1L)).thenThrow(new JpaSystemException(
                new RuntimeException(new SQLException("This connection has been closed.", "08003"))));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/products/1"))
                .andExpect(MockMvcResultMatchers.status().isServiceUnavailable());
    }

    @Test
    void returnsServiceUnavailableWhenDatabaseIsShuttingDown() throws Exception {
        when(productRepository.findAll()).thenThrow(new JpaSystemException(new RuntimeException(
                new SQLException("FATAL: terminating connection due to administrator command", "57P01"))));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/products"))
                .andExpect(MockMvcResultMatchers.status().isServiceUnavailable());
    }

    @Test
    void returnsServiceUnavailableWhenRollbackFailsOnClosedConnection() throws Exception {
        when(productRepository.findAll()).thenThrow(new JpaSystemException(new RuntimeException(
                "Unable to rollback against JDBC Connection", new SQLException("Connection is closed"))));

        mockMvc.perform(MockMvcRequestBuilders.get("/api/products"))
                .andExpect(MockMvcResultMatchers.status().isServiceUnavailable());
    }

    @Test
    void doesNotReportOtherDatabaseErrorsAsUnavailable() {
        when(productRepository.findAll()).thenThrow(new DataIntegrityViolationException("constraint violated"));

        assertThrows(Exception.class, () -> mockMvc.perform(MockMvcRequestBuilders.get("/api/products")));
    }
}