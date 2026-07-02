package com.example.inventory_management_api.repository;

import com.example.inventory_management_api.model.StockTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface StockTransactionRepository extends JpaRepository<StockTransaction, Long> {
    List<StockTransaction> findByProduct_IdOrderByTimestampDesc(Long productId);
}
