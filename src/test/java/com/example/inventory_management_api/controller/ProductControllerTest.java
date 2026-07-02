package com.example.inventory_management_api.controller;

import tools.jackson.databind.ObjectMapper;
import com.example.inventory_management_api.dto.ProductCreateRequest;
import com.example.inventory_management_api.dto.StockUpdateRequest;
import com.example.inventory_management_api.model.Product;
import com.example.inventory_management_api.repository.ProductRepository;
import com.example.inventory_management_api.repository.StockTransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StockTransactionRepository transactionRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        productRepository.deleteAll();
    }

    @Test
    void testCreateProduct_Success() throws Exception {
        ProductCreateRequest request = new ProductCreateRequest("Laptop", "LAP123", "Gaming Laptop", 1200.0, 10);

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.name", is("Laptop")))
                .andExpect(jsonPath("$.sku", is("LAP123")))
                .andExpect(jsonPath("$.price", is(1200.0)))
                .andExpect(jsonPath("$.stock", is(10)));
    }

    @Test
    void testCreateProduct_ValidationFailure() throws Exception {
        // Name empty, negative price, negative initial stock
        ProductCreateRequest request = new ProductCreateRequest("", "LAP123", "Gaming Laptop", -5.0, -10);

        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation Error")))
                .andExpect(jsonPath("$.errors.name", notNullValue()))
                .andExpect(jsonPath("$.errors.price", notNullValue()))
                .andExpect(jsonPath("$.errors.initialStock", notNullValue()));
    }

    @Test
    void testCreateProduct_DuplicateSku() throws Exception {
        ProductCreateRequest request1 = new ProductCreateRequest("Laptop", "LAP123", "Gaming Laptop", 1200.0, 10);
        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request1)))
                .andExpect(status().isCreated());

        ProductCreateRequest request2 = new ProductCreateRequest("Another Laptop", "LAP123", "Another one", 900.0, 5);
        mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request2)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("already exists")));
    }

    @Test
    void testStockIn_Success() throws Exception {
        Product product = productRepository.save(Product.builder()
                .name("Keyboard")
                .sku("KEY456")
                .price(45.0)
                .stock(5)
                .build());

        StockUpdateRequest updateRequest = new StockUpdateRequest(10, "New stock arrival");

        mockMvc.perform(post("/api/products/" + product.getId() + "/stock-in")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock", is(15)));

        // Verify stock endpoint
        mockMvc.perform(get("/api/products/" + product.getId() + "/stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock", is(15)));
    }

    @Test
    void testStockOut_Success() throws Exception {
        Product product = productRepository.save(Product.builder()
                .name("Mouse")
                .sku("MOU789")
                .price(25.0)
                .stock(10)
                .build());

        StockUpdateRequest updateRequest = new StockUpdateRequest(4, "Sale");

        mockMvc.perform(post("/api/products/" + product.getId() + "/stock-out")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stock", is(6)));
    }

    @Test
    void testStockOut_InsufficientStock() throws Exception {
        Product product = productRepository.save(Product.builder()
                .name("Monitor")
                .sku("MON101")
                .price(200.0)
                .stock(5)
                .build());

        StockUpdateRequest updateRequest = new StockUpdateRequest(6, "Big Order");

        mockMvc.perform(post("/api/products/" + product.getId() + "/stock-out")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Insufficient stock")));
    }

    @Test
    void testStockIn_InvalidQuantity() throws Exception {
        Product product = productRepository.save(Product.builder()
                .name("Keyboard")
                .sku("KEY456")
                .price(45.0)
                .stock(5)
                .build());

        StockUpdateRequest updateRequest = new StockUpdateRequest(-5, "Invalid entry");

        mockMvc.perform(post("/api/products/" + product.getId() + "/stock-in")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(updateRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("Validation Error")));
    }

    @Test
    void testGetTransactionHistory() throws Exception {
        // Create product with initial stock 10
        ProductCreateRequest request = new ProductCreateRequest("Laptop", "LAP123", "Gaming Laptop", 1200.0, 10);
        String responseStr = mockMvc.perform(post("/api/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        Product createdProduct = objectMapper.readValue(responseStr, Product.class);

        // Perform stock-in
        mockMvc.perform(post("/api/products/" + createdProduct.getId() + "/stock-in")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StockUpdateRequest(5, "Stock In Note"))))
                .andExpect(status().isOk());

        // Perform stock-out
        mockMvc.perform(post("/api/products/" + createdProduct.getId() + "/stock-out")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new StockUpdateRequest(3, "Stock Out Note"))))
                .andExpect(status().isOk());

        // Fetch transaction history
        mockMvc.perform(get("/api/products/" + createdProduct.getId() + "/transactions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[0].transactionType", is("STOCK_OUT")))
                .andExpect(jsonPath("$[0].quantity", is(3)))
                .andExpect(jsonPath("$[0].note", is("Stock Out Note")))
                .andExpect(jsonPath("$[1].transactionType", is("STOCK_IN")))
                .andExpect(jsonPath("$[1].quantity", is(5)))
                .andExpect(jsonPath("$[1].note", is("Stock In Note")))
                .andExpect(jsonPath("$[2].transactionType", is("STOCK_IN")))
                .andExpect(jsonPath("$[2].quantity", is(10)))
                .andExpect(jsonPath("$[2].note", containsString("Initial stock setup")));
    }
}
