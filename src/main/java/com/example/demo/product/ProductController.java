package com.example.demo.product;

import com.example.demo.product.dto.CreateProductReq;
import com.example.demo.stock.ProductStock;
import com.example.demo.stock.ProductStockRepository;
import com.example.demo.stock.StockService;
import com.example.demo.stock.dto.ReserveStockReq;
import com.example.demo.stock.dto.UpdateStockReq;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/products")
public class ProductController {
    private final ProductRepository repo;
    private final ProductStockRepository stockRepo;
    private final StockService stockService;

    public ProductController(ProductRepository repo,ProductStockRepository stockRepo,StockService stockService)
    {
        this.repo = repo;
        this.stockRepo = stockRepo;
        this.stockService = stockService;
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
        return repo.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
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
        var product = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Product not found"));
        // 更新
        product.setName(req.name().trim());
        product.setPrice(req.price());

        return repo.save(product);
    }

    @PutMapping("/{id}/stock")
    public ProductStock updateStock(@PathVariable UUID id,@Valid @RequestBody UpdateStockReq req){
        return stockService.updateStock(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        if (!repo.existsById(id)) {
            throw new IllegalArgumentException("Product not found");
        }
        repo.deleteById(id);
    }

    @PostMapping("/{id}/stock/reserve")
    public ProductStock reserve(@PathVariable UUID id,@Valid @RequestBody ReserveStockReq req) {
        return stockService.reserve(id, req);
    }

    @PostMapping("/{id}/")
    public ProductStock release(@PathVariable UUID id,@Valid @RequestBody ReserveStockReq req) {
        return stockService.release(id, req);
    }

}
