package com.supply.swift.repository;

import com.supply.swift.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Integer> {
    List<Product> findByCategory(String category);
    List<Product> findByProductNameContainingIgnoreCase(String name);
}
