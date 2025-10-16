package com.example.demo.product;

import com.example.demo.product.dto.CreateProductReq;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class ProductService {

    private final ProductRepository repo;
    private final RedisTemplate<String, Product> redisTemplate;

    public ProductService(ProductRepository repo, RedisTemplate<String, Product> redisTemplate) {
        this.repo = repo;
        this.redisTemplate = redisTemplate;
    }

    public Product getProduct(UUID id) {
        String key = "product:" + id;

        // 1️ 先從 Redis 拿資料
        Object cached = redisTemplate.opsForValue().get(key);
        if (cached != null && cached instanceof Product) {
            System.out.println("從 Redis 快取取得資料 ✅");
            return (Product) cached;
        }

        // 2 Redis 沒有 → 查 DB
        Product product = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));


        // 3️ 寫回 Redis 快取，設定 TTL 5 分鐘
        // 隨機在 5 分鐘的基礎上增加 0 到 60 秒的隨機時間
        long ttlSeconds = 5 * 60 + (int)(Math.random() * 60);
        redisTemplate.opsForValue().set(key, product, ttlSeconds, TimeUnit.SECONDS);

        System.out.println("從 DB 查詢並快取入 Redis ✅");
        return product;
    }

    // 在更新或刪除後清除快取
    public void evictProduct(UUID id) {
        String key = "product:" + id;
        redisTemplate.delete(key);
    }

    public Product updateProduct(UUID id, CreateProductReq req) {
        Product product = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));

        product.setName(req.name().trim());
        product.setPrice(req.price());
        Product saved = repo.save(product);

        // 🧹 清除舊快取
        evictProduct(id);

        // 🧠 也可以重新快取最新版本（可選）
        redisTemplate.opsForValue().set("product:" + id, saved, 5, TimeUnit.MINUTES);
        System.out.println("更新商品並重建快取 ✅");
        return saved;
    }

    public void deleteProduct(UUID id) {
        if (!repo.existsById(id)) {
            throw new IllegalArgumentException("Product not found");
        }
        repo.deleteById(id);

        // 🧹 同步刪快取
        evictProduct(id);
        System.out.println("刪除商品並清除快取 ✅");
    }
}
