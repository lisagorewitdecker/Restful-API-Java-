package com.example.demo.controller;

import com.example.demo.model.Product;
import com.example.demo.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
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
}