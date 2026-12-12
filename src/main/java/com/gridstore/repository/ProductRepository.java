package com.gridstore.repository;

import com.gridstore.model.Category;
import com.gridstore.model.Product;
import com.gridstore.model.ProductData;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface ProductRepository {
    List<Product> findAll(Category category);

    List<ProductData> findSummaries();

    Product findById(int id);

    Map<Integer, Product> findByIds(Collection<Integer> ids);

    int insert(Product product);

    boolean update(Product product);

    boolean updatePrice(int id, long revision, BigDecimal price);

    boolean delete(int id, long revision);

    ProductData findForUpdate(int id);

    void decreaseStock(int id, int quantity);
}
