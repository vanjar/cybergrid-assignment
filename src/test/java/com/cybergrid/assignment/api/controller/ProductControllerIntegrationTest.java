package com.cybergrid.assignment.api.controller;

import com.cybergrid.assignment.api.dto.ProductDto;
import com.cybergrid.assignment.api.model.Product;
import com.cybergrid.assignment.api.repository.ProductRepository;
import com.cybergrid.assignment.api.security.jwt.JwtTokenUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource("classpath:application.test.properties")
@AutoConfigureMockMvc
@Testcontainers
public class ProductControllerIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);

        // Ensure Flyway migrations run against the test container
        registry.add("spring.flyway.enabled", () -> "true");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    private Product testProduct;
    private String adminToken;
    private String userToken;

    @BeforeEach
    void setUp() {
        // Clean up before each test
        productRepository.deleteAll();

        // Create test product
        testProduct = new Product("Test Product", "Test Description", new BigDecimal("19.99"));
        testProduct = productRepository.save(testProduct);

        // Generate auth tokens
        adminToken = createAdminToken();
        userToken = createUserToken();
    }

    @AfterEach
    void tearDown() {
        productRepository.deleteAll();
    }

    private String createAdminToken() {
        UserDetails adminUser = new User(
                "admin",
                "password",
                List.of(
                        new SimpleGrantedAuthority("ROLE_ADMIN"),
                        new SimpleGrantedAuthority("ROLE_USER")
                )
        );
        return jwtTokenUtil.generateToken(adminUser);
    }

    private String createUserToken() {
        UserDetails regularUser = new User(
                "user",
                "password",
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER"))
        );
        return jwtTokenUtil.generateToken(regularUser);
    }

    @Test
    @DisplayName("Test container should be running")
    void testContainerIsRunning() {
        assertTrue(postgres.isRunning());
    }

    @Test
    @DisplayName("Get all products should return all products")
    void getAllProducts_ShouldReturnAllProducts() throws Exception {
        // Add another product
        Product anotherProduct = new Product("Another Product", "Another Description", new BigDecimal("29.99"));
        productRepository.save(anotherProduct);

        mockMvc.perform(get("/api")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name", is(testProduct.getName())))
                .andExpect(jsonPath("$[1].name", is(anotherProduct.getName())));
    }

    @Test
    @DisplayName("Get product by id with valid id should return product")
    void getProductById_WithValidId_ShouldReturnProduct() throws Exception {
        mockMvc.perform(get("/api/{id}", testProduct.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id", is(testProduct.getId().intValue())))
                .andExpect(jsonPath("$.name", is(testProduct.getName())))
                .andExpect(jsonPath("$.description", is(testProduct.getDescription())))
                .andExpect(jsonPath("$.price", is(testProduct.getPrice().doubleValue())));
    }

    @Test
    @DisplayName("Get product by id with invalid id should return not found")
    void getProductById_WithInvalidId_ShouldReturnNotFound() throws Exception {
        mockMvc.perform(get("/api/{id}", 999L)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Create product with valid data should create and return product")
    void createProduct_WithValidData_ShouldCreateAndReturnProduct() throws Exception {
        ProductDto newProductDto = new ProductDto();
        newProductDto.setName("New Product");
        newProductDto.setDescription("New Description");
        newProductDto.setPrice(new BigDecimal("39.99"));

        mockMvc.perform(post("/api")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newProductDto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is(newProductDto.getName())))
                .andExpect(jsonPath("$.description", is(newProductDto.getDescription())))
                .andExpect(jsonPath("$.price", is(newProductDto.getPrice().doubleValue())));

        assertEquals(2, productRepository.count());
    }

    @Test
    @DisplayName("Create product with invalid data should return bad request")
    void createProduct_WithInvalidData_ShouldReturnBadRequest() throws Exception {
        ProductDto invalidProductDto = new ProductDto();
        // Missing name (which is required)
        invalidProductDto.setDescription("Invalid Description");
        invalidProductDto.setPrice(new BigDecimal("49.99"));

        mockMvc.perform(post("/api")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidProductDto)))
                .andExpect(status().isBadRequest());

        assertEquals(1, productRepository.count());
    }

    @Test
    @DisplayName("Create product with USER_ROLE should return forbidden")
    void createProduct_WithUserRole_ShouldReturnForbidden() throws Exception {
        ProductDto newProductDto = new ProductDto();
        newProductDto.setName("New Product");
        newProductDto.setDescription("New Description");
        newProductDto.setPrice(new BigDecimal("39.99"));

        mockMvc.perform(post("/api")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(newProductDto)))
                .andExpect(status().isForbidden());

        assertEquals(1, productRepository.count());
    }

    @Test
    @DisplayName("Update product with valid data should update and return product")
    void updateProduct_WithValidData_ShouldUpdateAndReturnProduct() throws Exception {
        ProductDto updateProductDto = new ProductDto();
        updateProductDto.setName("Updated Product");
        updateProductDto.setDescription("Updated Description");
        updateProductDto.setPrice(new BigDecimal("59.99"));

        mockMvc.perform(put("/api/{id}", testProduct.getId())
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateProductDto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(testProduct.getId().intValue())))
                .andExpect(jsonPath("$.name", is(updateProductDto.getName())))
                .andExpect(jsonPath("$.description", is(updateProductDto.getDescription())))
                .andExpect(jsonPath("$.price", is(updateProductDto.getPrice().doubleValue())));

        Product updatedProduct = productRepository.findById(testProduct.getId()).orElse(null);
        assertNotNull(updatedProduct);
        assertEquals("Updated Product", updatedProduct.getName());
        assertEquals("Updated Description", updatedProduct.getDescription());
        assertEquals(0, new BigDecimal("59.99").compareTo(updatedProduct.getPrice()));
    }

    @Test
    @DisplayName("Update product with invalid id should return not found")
    void updateProduct_WithInvalidId_ShouldReturnNotFound() throws Exception {
        ProductDto updateProductDto = new ProductDto();
        updateProductDto.setName("Updated Product");
        updateProductDto.setDescription("Updated Description");
        updateProductDto.setPrice(new BigDecimal("59.99"));

        mockMvc.perform(put("/api/{id}", 999L)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateProductDto)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Delete product with valid id should delete product")
    void deleteProduct_WithValidId_ShouldDeleteProduct() throws Exception {
        mockMvc.perform(delete("/api/{id}", testProduct.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        assertFalse(productRepository.existsById(testProduct.getId()));
    }

    @Test
    @DisplayName("Delete product with invalid id should return not found")
    void deleteProduct_WithInvalidId_ShouldReturnNotFound() throws Exception {
        mockMvc.perform(delete("/api/{id}", 999L)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Delete product with user role should return forbidden")
    void deleteProduct_WithUserRole_ShouldReturnForbidden() throws Exception {
        mockMvc.perform(delete("/api/{id}", testProduct.getId())
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        assertTrue(productRepository.existsById(testProduct.getId()));
    }
}