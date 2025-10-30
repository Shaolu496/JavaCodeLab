package com.example.demo.coupon;

import com.example.demo.coupon.dto.CreateCouponReq;
import com.example.demo.coupon.dto.UpdateCouponReq;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/v1/coupons")
public class CouponController {
    private final CouponRepository repo;

    public CouponController(CouponRepository repo) {
        this.repo = repo;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public  Coupon create(@Valid @RequestBody CreateCouponReq req){
        // 建立 entity
        Coupon entity = new Coupon();
        entity.setCode(req.code().trim());
        entity.setType(req.type());
        entity.setValue(req.value());
        entity.setActive(req.active());
        //選填欄位：補預設
        entity.setMinAmount(req.minAmount() == null ? java.math.BigDecimal.ZERO : req.minAmount());
        entity.setValidFrom(req.validFrom());
        entity.setValidTo(req.validTo());

        return repo.save(entity);
    }

    @GetMapping("/{id}")
    public Coupon findById(@PathVariable UUID id){
        return repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Coupon not found"));
    }

    @GetMapping
    public Page<Coupon> list(@RequestParam(defaultValue = "0") int page,
                             @RequestParam(defaultValue = "20") int size,
                             @RequestParam(required = false) String code
                             ){
        Pageable pageable = PageRequest.of(page,
                Math.min(size,100),
                Sort.by(Sort.Direction.DESC,"validFrom").descending());

        if(code == null || code.isEmpty()){
            return repo.findAll(pageable);
        }
        else
        {
         return repo.findByCodeContainingIgnoreCase(code.trim(),pageable);
        }

    }

    @PutMapping("/{id}")
    public Coupon update(@PathVariable UUID id,
                         @Valid @RequestBody UpdateCouponReq req
                         ){
        var coupon = repo.findById(id).orElseThrow(() -> new IllegalArgumentException("Coupon not found"));

        coupon.setCode(req.code().trim());
        coupon.setType(req.type());
        coupon.setValue(req.value());
        coupon.setActive(req.active());
        coupon.setMinAmount(req.minAmount() == null ? java.math.BigDecimal.ZERO : req.minAmount());
        coupon.setValidFrom(req.validFrom());
        coupon.setValidTo(req.validTo());

        return repo.save(coupon);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable java.util.UUID id) {
        if (!repo.existsById(id)) {
            throw new IllegalArgumentException("Coupon not found");
        }
        repo.deleteById(id);
    }


}
