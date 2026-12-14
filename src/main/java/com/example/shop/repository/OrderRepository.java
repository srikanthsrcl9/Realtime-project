package com.example.shop.repository;

import com.example.shop.model.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<PurchaseOrder, Long> {
    List<PurchaseOrder> findByUserEmailOrderByCreatedAtDesc(String email);
    List<PurchaseOrder> findAllByOrderByCreatedAtDesc();
}
