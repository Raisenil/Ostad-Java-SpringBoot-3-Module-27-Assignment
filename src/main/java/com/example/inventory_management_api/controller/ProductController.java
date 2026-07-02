package com.example.inventory_management_api.controller;

import com.example.inventory_management_api.dto.ProductCreateRequest;
import com.example.inventory_management_api.dto.StockUpdateRequest;
import com.example.inventory_management_api.model.Product;
import com.example.inventory_management_api.model.StockTransaction;
import com.example.inventory_management_api.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final InventoryService inventoryService;

    @PostMapping
    public ResponseEntity<Product> createProduct(@Valid @RequestBody ProductCreateRequest request) {
        Product createdProduct = inventoryService.createProduct(request);
        return new ResponseEntity<>(createdProduct, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {
        List<Product> products = inventoryService.getAllProducts();
        return ResponseEntity.ok(products);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable Long id) {
        Product product = inventoryService.getProductById(id);
        return ResponseEntity.ok(product);
    }

    @GetMapping("/{id}/stock")
    public ResponseEntity<Map<String, Object>> getCurrentStock(@PathVariable Long id) {
        // This will throw ResourceNotFoundException if the product doesn't exist
        Product product = inventoryService.getProductById(id);
        Map<String, Object> response = new HashMap<>();
        response.put("productId", product.getId());
        response.put("sku", product.getSku());
        response.put("name", product.getName());
        response.put("stock", product.getStock());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/stock-in")
    public ResponseEntity<Product> stockIn(
            @PathVariable Long id,
            @Valid @RequestBody StockUpdateRequest request) {
        Product updatedProduct = inventoryService.stockIn(id, request.getQuantity(), request.getNote());
        return ResponseEntity.ok(updatedProduct);
    }

    @PostMapping("/{id}/stock-out")
    public ResponseEntity<Product> stockOut(
            @PathVariable Long id,
            @Valid @RequestBody StockUpdateRequest request) {
        Product updatedProduct = inventoryService.stockOut(id, request.getQuantity(), request.getNote());
        return ResponseEntity.ok(updatedProduct);
    }

    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<StockTransaction>> getTransactionHistory(@PathVariable Long id) {
        List<StockTransaction> history = inventoryService.getTransactionHistory(id);
        return ResponseEntity.ok(history);
    }
}
