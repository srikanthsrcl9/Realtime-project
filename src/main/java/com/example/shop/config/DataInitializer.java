package com.example.shop.config;

import com.example.shop.model.*;
import com.example.shop.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {
    private final RoleRepository roles;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final PasswordEncoder encoder;
    @Value("${app.seed-admin-email:admin@example.com}") private String adminEmail;
    @Value("${app.seed-admin-password:Admin123!}") private String adminPassword;

    @Override
    @Transactional
    public void run(String... args) {
        Role adminRole = roles.findByName(RoleName.ADMIN).orElseGet(() -> roles.save(new Role(RoleName.ADMIN)));
        roles.findByName(RoleName.CUSTOMER).orElseGet(() -> roles.save(new Role(RoleName.CUSTOMER)));
        if (!users.existsByEmail(adminEmail.toLowerCase())) {
            User admin = new User();
            admin.setName("Shop Administrator");
            admin.setEmail(adminEmail.toLowerCase());
            admin.setPassword(encoder.encode(adminPassword));
            admin.setRole(adminRole);
            users.save(admin);
        }
        if (categories.count() == 0) {
            Category electronics = new Category();
            electronics.setName("Electronics");
            electronics.setDescription("Everyday technology and accessories");
            categories.save(electronics);
            Category home = new Category();
            home.setName("Home");
            home.setDescription("Useful items for your home");
            categories.save(home);
            Product product = new Product();
            product.setName("Wireless Headphones");
            product.setDescription("Comfortable wireless headphones for everyday listening.");
            product.setPrice(new BigDecimal("59.99"));
            product.setStock(25);
            product.setCategory(electronics);
            products.save(product);
        }
    }
}
