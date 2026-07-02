package com.example.inventory_management_api.service;

import com.example.inventory_management_api.dto.ProductCreateRequest;
import com.example.inventory_management_api.exception.InsufficientStockException;
import com.example.inventory_management_api.exception.ResourceNotFoundException;
import com.example.inventory_management_api.model.Product;
import com.example.inventory_management_api.model.StockTransaction;
import com.example.inventory_management_api.model.TransactionType;
import com.example.inventory_management_api.repository.ProductRepository;
import com.example.inventory_management_api.repository.StockTransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final ProductRepository productRepository;
    private final StockTransactionRepository transactionRepository;

    @Transactional
    public Product createProduct(ProductCreateRequest request) {
        if (productRepository.existsBySku(request.getSku())) {
            throw new IllegalArgumentException("Product with SKU '" + request.getSku() + "' already exists");
        }

        Product product = Product.builder()
                .name(request.getName())
                .sku(request.getSku())
                .description(request.getDescription())
                .price(request.getPrice())
                .stock(request.getInitialStock())
                .build();

        Product savedProduct = productRepository.save(product);

        if (request.getInitialStock() > 0) {
            StockTransaction transaction = StockTransaction.builder()
                    .product(savedProduct)
                    .transactionType(TransactionType.STOCK_IN)
                    .quantity(request.getInitialStock())
                    .timestamp(LocalDateTime.now())
                    .note(request.getDescription() != null && !request.getDescription().isBlank() 
                            ? "Initial stock setup. " + request.getDescription() 
                            : "Initial stock setup")
                    .build();
            transactionRepository.save(transaction);
        }

        return savedProduct;
    }

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    @Transactional
    public Product stockIn(Long id, Integer quantity, String note) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Stock-in quantity must be greater than zero");
        }

        Product product = getProductById(id);
        product.setStock(product.getStock() + quantity);
        Product updatedProduct = productRepository.save(product);

        StockTransaction transaction = StockTransaction.builder()
                .product(updatedProduct)
                .transactionType(TransactionType.STOCK_IN)
                .quantity(quantity)
                .timestamp(LocalDateTime.now())
                .note(note != null && !note.isBlank() ? note : "Stock In")
                .build();
        transactionRepository.save(transaction);

        return updatedProduct;
    }

    @Transactional
    public Product stockOut(Long id, Integer quantity, String note) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Stock-out quantity must be greater than zero");
        }

        Product product = getProductById(id);
        if (product.getStock() < quantity) {
            throw new InsufficientStockException("Insufficient stock for product id " + id 
                    + ". Available: " + product.getStock() + ", Requested: " + quantity);
        }

        product.setStock(product.getStock() - quantity);
        Product updatedProduct = productRepository.save(product);

        StockTransaction transaction = StockTransaction.builder()
                .product(updatedProduct)
                .transactionType(TransactionType.STOCK_OUT)
                .quantity(quantity)
                .timestamp(LocalDateTime.now())
                .note(note != null && !note.isBlank() ? note : "Stock Out")
                .build();
        transactionRepository.save(transaction);

        return updatedProduct;
    }

    public Integer getCurrentStock(Long id) {
        return getProductById(id).getStock();
    }

    public List<StockTransaction> getTransactionHistory(Long productId) {
        // Verify product exists first
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found with id: " + productId);
        }
        return transactionRepository.findByProduct_IdOrderByTimestampDesc(productId);
    }
}
