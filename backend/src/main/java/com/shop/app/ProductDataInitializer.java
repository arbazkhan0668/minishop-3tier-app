package com.shop.app;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class ProductDataInitializer implements CommandLineRunner {
    private final ProductRepository productRepository;

    public ProductDataInitializer(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void run(String... args) {
        if (productRepository.count() > 0) {
            return;
        }

        productRepository.saveAll(List.of(
                product("Everyday Backpack", 1499.00, "Accessories",
                        "A lightweight backpack for work, college, and weekend trips."),
                product("Wireless Headphones", 2499.00, "Electronics",
                        "Comfortable over-ear headphones for music and calls."),
                product("Desk Plant", 399.00, "Home",
                        "A low-maintenance touch of green for your desk or shelf."),
                product("Steel Water Bottle", 599.00, "Accessories",
                        "A reusable bottle to keep with you throughout the day."),
                product("LED Desk Lamp", 1199.00, "Home",
                        "A compact lamp with adjustable light for your workspace.")));
    }

    private Product product(String name, Double price, String category, String description) {
        Product product = new Product();
        product.setName(name);
        product.setPrice(price);
        product.setCategory(category);
        product.setDescription(description);
        return product;
    }
}
