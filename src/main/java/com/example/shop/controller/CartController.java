package com.example.shop.controller;

import com.example.shop.dto.ApiDtos.*;
import com.example.shop.service.CartOrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
@Validated
@Profile("cart")
public class CartController {
    private final CartOrderService service;

    @GetMapping
    public CartResponse view(Authentication auth) { return service.viewCart(auth.getName()); }

    @PostMapping("/items/{productId}")
    public CartResponse add(Authentication auth, @PathVariable Long productId,
                            @RequestParam(defaultValue = "1") @Min(1) @Max(999) int quantity) {
        return service.add(auth.getName(), productId, quantity);
    }

    @PutMapping("/items/{productId}")
    public CartResponse update(Authentication auth, @PathVariable Long productId,
                               @Valid @RequestBody QuantityRequest request) {
        return service.update(auth.getName(), productId, request.quantity());
    }

    @DeleteMapping("/items/{productId}")
    public CartResponse remove(Authentication auth, @PathVariable Long productId) {
        return service.remove(auth.getName(), productId);
    }
}
