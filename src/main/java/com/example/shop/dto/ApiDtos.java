package com.example.shop.dto;

import com.example.shop.model.OrderStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {}

    public record RegisterRequest(@NotBlank @Size(max = 100) String name,
                                  @NotBlank @Email @Size(max = 150) String email,
                                  @NotBlank @Size(min = 8, max = 72) String password) {}
    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}
    public record AuthResponse(String token, String tokenType, Long id, String name, String email, String role) {}
    public record UserResponse(Long id, String name, String email, String role, Instant createdAt) {}
    public record CategoryRequest(@NotBlank @Size(max = 100) String name, @Size(max = 500) String description) {}
    public record CategoryResponse(Long id, String name, String description) implements java.io.Serializable {}
    public record ProductRequest(@NotBlank @Size(max = 160) String name, @Size(max = 2000) String description,
                                 @NotNull @DecimalMin(value = "0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
                                 @NotNull @PositiveOrZero Integer stock, @Size(max = 1000) String imageUrl,
                                 @NotNull Long categoryId) {}
    public record ProductResponse(Long id, String name, String description, BigDecimal price, Integer stock,
                                  String imageUrl, Long categoryId, String categoryName) implements java.io.Serializable {}
    public record QuantityRequest(@NotNull @Min(1) @Max(999) Integer quantity) {}
    public record CartLineResponse(Long productId, String name, String imageUrl, BigDecimal unitPrice,
                                   Integer quantity, BigDecimal subtotal) {}
    public record CartResponse(Long id, List<CartLineResponse> items, BigDecimal total) {}
    public record OrderLineResponse(Long productId, String name, String imageUrl, BigDecimal unitPrice, Integer quantity,
                                    BigDecimal subtotal) {}
    public record OrderResponse(Long id, String status, BigDecimal total, Instant createdAt,
                                String customerEmail, List<OrderLineResponse> items) {}
    public record StatusRequest(@NotNull OrderStatus status) {}
}
