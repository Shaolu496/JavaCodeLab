package com.example.demo.inventory;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.UUID;

import jakarta.persistence.LockModeType;

public interface ProductStockRepository extends JpaRepository<ProductStock, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<ProductStock> findAllByProductIdIn(List<UUID> productIds);
}
