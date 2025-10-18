package com.example.demo.product;

import com.example.demo.product.dto.CreateProductReq;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;

import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ProductService {

    private final ProductRepository repo;
    private final RedisTemplate<String, Product> redisTemplate;

    // ✅ 統計用
    private final AtomicInteger cacheHits = new AtomicInteger(0);
    private final AtomicInteger cacheMisses = new AtomicInteger(0);

    public ProductService(ProductRepository repo, RedisTemplate<String, Product> redisTemplate) {
        this.repo = repo;
        this.redisTemplate = redisTemplate;
    }

    @Retryable(
            value = { org.springframework.data.redis.RedisConnectionFailureException.class },
            maxAttempts = 3,
            backoff = @Backoff(delay = 1000)
    )
    @CircuitBreaker(name = "redisCache", fallbackMethod = "fallbackToDb")
    public Product getProduct(UUID id) {
        String key = "product:" + id;

        // 1 從Redis 查
        Product cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            System.out.println("從 Redis 快取取得資料 ✅");
            return cached;
        }

        // 2 Redis 沒有 → 查 DB
        Product product = repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));


        // 3️ 寫回 Redis 快取，設定 TTL 5 分鐘
        // 隨機在 5 分鐘的基礎上增加 0 到 60 秒的隨機時間
        long ttlSeconds = 5 * 60 + (int)(Math.random() * 60);

        try {
            redisTemplate.opsForValue().set(key, product, ttlSeconds, TimeUnit.SECONDS);
        } catch (Exception e) {
            System.err.println("⚠️ Redis 寫入失敗（略過）: " + e.getMessage());
        }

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

    public int getCacheHits() {
        return cacheHits.get();
    }

    public int getCacheMisses() {
        return cacheMisses.get();
    }

    // 🚨 Redis 熔斷後的 fallback
    public Product fallbackToDb(UUID id, Throwable ex) {
        System.err.println("⚠️ Redis 無法使用，進入熔斷降級模式：" + ex.getMessage());
        return repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
    }
}
