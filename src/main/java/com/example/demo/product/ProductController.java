package com.example.demo.product;

import com.example.demo.product.dto.CreateProductReq;
import com.example.demo.inventory.ProductStock;
import com.example.demo.inventory.ProductStockRepository;
import com.example.demo.inventory.StockService;
import com.example.demo.inventory.dto.ReserveStockReq;
import com.example.demo.inventory.dto.UpdateStockReq;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final ProductRepository repo;
    private final ProductStockRepository stockRepo;
    private final StockService stockService;
    private final ProductService productService;

    public ProductController(ProductRepository repo,ProductStockRepository stockRepo,StockService stockService,ProductService productService)
    {
        this.repo = repo;
        this.stockRepo = stockRepo;
        this.stockService = stockService;
        this.productService = productService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Product create(@Valid @RequestBody CreateProductReq req){
        // 建立 entity
        Product entity = new Product();
        entity.setSku(req.sku().trim());
        entity.setName(req.name());
        entity.setPrice(req.price());

        Product saved = repo.save(entity);

        ProductStock stock = new ProductStock();
        stock.setProductId(saved.getId());
        stock.setOnHand(0);
        stock.setAllocated(0);
        stockRepo.save(stock);


        return saved;
    }

    @GetMapping("/{id}")
    public Product getOne(@PathVariable UUID id) {
//        return repo.findById(id)
//                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        return productService.getProduct(id);
    }

    @GetMapping
    public List<Product> list(@RequestParam(required = false) String sku) {
        if (sku != null && !sku.isBlank()) {
            return repo.findBySku(sku.trim())
                    .map(java.util.List::of)
                    .orElse(java.util.List.of());
        }
        return repo.findAll();
    }

    @PutMapping("/{id}")
    public Product update(@PathVariable UUID id,@Valid @RequestBody CreateProductReq req){

        return productService.updateProduct(id, req);
    }

    @PutMapping("/{id}/stock")
    public ProductStock updateStock(@PathVariable UUID id,@Valid @RequestBody UpdateStockReq req){
        return stockService.updateStock(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        productService.deleteProduct(id);
    }

    @PostMapping("/{id}/stock/reserve")
    public ProductStock reserve(@PathVariable UUID id,@Valid @RequestBody ReserveStockReq req) {
        return stockService.reserve(id, req);
    }

    @PostMapping("/{id}/")
    public ProductStock release(@PathVariable UUID id,@Valid @RequestBody ReserveStockReq req) {
        return stockService.release(id, req);
    }

    @GetMapping("/cache/stats")
    public Map<String, Integer> getCacheStats() {
        Map<String, Integer> stats = new HashMap<>();
        stats.put("hits", productService.getCacheHits());
        stats.put("misses", productService.getCacheMisses());
        return stats;
    }


}
