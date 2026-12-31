package com.adp.bizora.products.domain;

import java.util.List;
import java.util.Optional;

public interface ProductRepository {
    List<Product> findAll();
    Optional<Product> findById(ProductId id);
    void save(Product product);
    void remove(ProductId id);
}
