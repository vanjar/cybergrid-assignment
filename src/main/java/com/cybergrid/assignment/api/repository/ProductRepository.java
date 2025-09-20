package com.cybergrid.assignment.api.repository;

import com.cybergrid.assignment.api.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    // Crud out of the box
}