package com.example.shop.config;

import com.example.shop.model.*;
import com.example.shop.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
@Profile("backend")
public class DataInitializer implements CommandLineRunner {
    private final RoleRepository roles;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final PasswordEncoder encoder;
    private final CacheManager cacheManager;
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
        Category electronics = category("Electronics", "Everyday technology and accessories");
        Category home = category("Home", "Useful items for your home");
        Category sports = category("Sports & Outdoors", "Gear for active days and outdoor adventures");
        Category accessories = category("Accessories", "Everyday carry and useful accessories");

        List<SeedProduct> catalog = List.of(
                new SeedProduct("Wireless Headphones", "Comfortable wireless headphones for everyday listening.", "59.99", 25, electronics, "wireless-headphones"),
                new SeedProduct("Bluetooth Speaker", "Portable speaker with rich sound for home or travel.", "39.99", 30, electronics, "bluetooth-speaker"),
                new SeedProduct("Mechanical Keyboard", "Responsive mechanical keyboard for work and play.", "79.99", 18, electronics, "mechanical-keyboard"),
                new SeedProduct("Wireless Mouse", "Ergonomic wireless mouse with precise tracking.", "24.99", 40, electronics, "wireless-mouse"),
                new SeedProduct("Smart Watch", "Everyday smartwatch with a bright digital display.", "99.99", 16, electronics, "smart-watch"),
                new SeedProduct("Digital Camera", "Compact digital camera for capturing everyday moments.", "149.99", 10, electronics, "digital-camera"),
                new SeedProduct("Wireless Earbuds", "Lightweight wireless earbuds with a compact charging case.", "49.99", 28, electronics, "wireless-earbuds"),
                new SeedProduct("Ceramic Coffee Mug", "Durable ceramic mug for your favorite hot drinks.", "12.99", 50, home, "ceramic-coffee-mug"),
                new SeedProduct("Table Lamp", "Modern table lamp with a soft, warm glow.", "34.99", 20, home, "table-lamp"),
                new SeedProduct("Indoor Planter", "Minimal ceramic planter for small indoor plants.", "18.99", 24, home, "indoor-planter"),
                new SeedProduct("Desk Organizer", "Keep pens and desk essentials neatly arranged.", "16.99", 32, home, "desk-organizer"),
                new SeedProduct("Cotton Throw Blanket", "Soft woven throw blanket for a cozy home.", "42.99", 14, home, "cotton-throw-blanket"),
                new SeedProduct("Yoga Mat", "Comfortable non-slip mat for stretching and yoga.", "29.99", 22, sports, "yoga-mat"),
                new SeedProduct("Water Bottle", "Reusable stainless steel bottle for daily hydration.", "21.99", 35, sports, "water-bottle"),
                new SeedProduct("Travel Backpack", "Lightweight backpack with room for daily essentials.", "54.99", 19, accessories, "travel-backpack")
        );
        for (SeedProduct seed : catalog) {
            Product product = products.findByNameIgnoreCase(seed.name()).orElse(null);
            if (product != null) {
                if (product.getImageUrl() == null || product.getImageUrl().isBlank()) {
                    product.setImageUrl("/images/products/" + seed.imageName() + ".svg");
                    products.save(product);
                }
                continue;
            }
            product = new Product();
            product.setName(seed.name());
            product.setDescription(seed.description());
            product.setPrice(new BigDecimal(seed.price()));
            product.setStock(seed.stock());
            product.setCategory(seed.category());
            product.setImageUrl("/images/products/" + seed.imageName() + ".svg");
            products.save(product);
        }
        cacheManager.getCache("products").clear();
        cacheManager.getCache("product").clear();
        cacheManager.getCache("categories").clear();
    }

    private Category category(String name, String description) {
        return categories.findByNameIgnoreCase(name).orElseGet(() -> {
            Category category = new Category();
            category.setName(name);
            category.setDescription(description);
            return categories.save(category);
        });
    }

    private record SeedProduct(String name, String description, String price, int stock,
                               Category category, String imageName) {}
}
