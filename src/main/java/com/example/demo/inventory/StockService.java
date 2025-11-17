package com.example.demo.inventory;

import com.example.demo.inventory.dto.ReserveStockReq;
import com.example.demo.inventory.dto.UpdateStockReq;
import jakarta.transaction.Transactional;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class StockService {
    private final ProductStockRepository repo;

    public StockService(ProductStockRepository repo) {
        this.repo = repo;
    }

    @Transactional
    public ProductStock updateStock(UUID productId, UpdateStockReq req) {
        var stock = repo.findById(productId).orElseThrow(()->new IllegalArgumentException("Stock Not Found"));

        stock.setOnHand(req.onHand());
        return repo.save(stock);
    }

    @Transactional
    public ProductStock reserve(UUID productId, ReserveStockReq req) {
        var stock = repo.findById(productId).orElseThrow(()->new IllegalArgumentException("Stock Not Found"));
        int available = stock.getOnHand() - stock.getAllocated();

        if(available < req.qty()){
            throw new InsufficientStockException("Insufficient stock");
        }

        stock.setAllocated(stock.getAllocated() + req.qty());
        return repo.save(stock);  // 有 @Version，併發衝突會丟 OptimisticLock 例外
    }

    @Transactional
    public ProductStock release(UUID productId, ReserveStockReq req) {
        var stock = repo.findById(productId).orElseThrow(()->new IllegalArgumentException("Stock  Not Found"));
        if(stock.getAllocated() < req.qty()){
            throw new IllegalArgumentException("Release exceeds allocated");
        }
        stock.setAllocated(stock.getAllocated() - req.qty());
        return repo.save(stock);
    }
}
