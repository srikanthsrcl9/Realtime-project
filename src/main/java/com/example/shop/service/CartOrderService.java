package com.example.shop.service;

import com.example.shop.dto.ApiDtos.*;
import com.example.shop.exception.ResourceNotFoundException;
import com.example.shop.events.OrderEventPublisher;
import com.example.shop.model.*;
import com.example.shop.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CartOrderService {
    private final CartRepository carts;
    private final CartItemRepository cartItems;
    private final ProductRepository products;
    private final UserRepository users;
    private final OrderRepository orders;
    private final OrderEventPublisher orderEvents;

    @Transactional(readOnly = true)
    public CartResponse viewCart(String email) { return cartDto(cartFor(email)); }

    @Transactional
    public CartResponse add(String email, Long productId, int quantity) {
        Cart cart = cartFor(email);
        Product product = productById(productId);
        CartItem item = cartItems.findByCartIdAndProductId(cart.getId(), productId).orElseGet(() -> {
            CartItem created = new CartItem();
            created.setCart(cart);
            created.setProduct(product);
            created.setQuantity(0);
            return created;
        });
        int next = item.getQuantity() + quantity;
        ensureStock(product, next);
        item.setQuantity(next);
        cartItems.save(item);
        return cartDto(cartFor(email));
    }

    @Transactional
    public CartResponse update(String email, Long productId, int quantity) {
        Cart cart = cartFor(email);
        CartItem item = cartItems.findByCartIdAndProductId(cart.getId(), productId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart item not found"));
        ensureStock(item.getProduct(), quantity);
        item.setQuantity(quantity);
        return cartDto(cart);
    }

    @Transactional
    public CartResponse remove(String email, Long productId) {
        Cart cart = cartFor(email);
        cartItems.deleteByCartIdAndProductId(cart.getId(), productId);
        return cartDto(cartFor(email));
    }

    @Transactional
    @CacheEvict(cacheNames = {"products", "product"}, allEntries = true)
    public OrderResponse placeOrder(String email) {
        Cart cart = cartFor(email);
        if (cart.getItems().isEmpty()) throw new IllegalStateException("Cannot place an order with an empty cart");
        PurchaseOrder order = new PurchaseOrder();
        order.setUser(users.findByEmail(email).orElseThrow(() -> new ResourceNotFoundException("User not found")));
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem cartItem : cart.getItems()) {
            Product product = productById(cartItem.getProduct().getId());
            ensureStock(product, cartItem.getQuantity());
            product.setStock(product.getStock() - cartItem.getQuantity());
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setQuantity(cartItem.getQuantity());
            item.setUnitPrice(product.getPrice());
            order.getItems().add(item);
            total = total.add(product.getPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity())));
        }
        order.setTotal(total);
        PurchaseOrder saved = orders.save(order);
        cart.getItems().clear();
        orderEvents.orderPlaced(saved);
        return orderDto(saved);
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> orderHistory(String email) {
        return orders.findByUserEmailOrderByCreatedAtDesc(email).stream().map(this::orderDto).toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> allOrders() {
        return orders.findAllByOrderByCreatedAtDesc().stream().map(this::orderDto).toList();
    }

    @Transactional
    public OrderResponse updateStatus(Long orderId, OrderStatus status) {
        PurchaseOrder order = orders.findById(orderId).orElseThrow(() -> new ResourceNotFoundException("Order not found"));
        order.setStatus(status);
        orderEvents.orderStatusChanged(order);
        return orderDto(order);
    }

    private Cart cartFor(String email) {
        return carts.findByUserEmail(email).orElseThrow(() -> new ResourceNotFoundException("Cart not found"));
    }

    private Product productById(Long id) {
        return products.findById(id).orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    }

    private void ensureStock(Product product, int requested) {
        if (requested > product.getStock())
            throw new IllegalArgumentException("Insufficient stock for " + product.getName());
    }

    private CartResponse cartDto(Cart cart) {
        List<CartLineResponse> items = cart.getItems().stream().map(item -> {
            BigDecimal subtotal = item.getProduct().getPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
            return new CartLineResponse(item.getProduct().getId(), item.getProduct().getName(),
                    item.getProduct().getImageUrl(), item.getProduct().getPrice(), item.getQuantity(), subtotal);
        }).toList();
        BigDecimal total = items.stream().map(CartLineResponse::subtotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(cart.getId(), items, total);
    }

    private OrderResponse orderDto(PurchaseOrder order) {
        List<OrderLineResponse> items = order.getItems().stream().map(item -> new OrderLineResponse(
                item.getProduct().getId(), item.getProduct().getName(), item.getProduct().getImageUrl(),
                item.getUnitPrice(), item.getQuantity(),
                item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))).toList();
        return new OrderResponse(order.getId(), order.getStatus().name(), order.getTotal(), order.getCreatedAt(),
                order.getUser().getEmail(), items);
    }
}
