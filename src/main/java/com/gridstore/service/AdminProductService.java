package com.gridstore.service;

import com.gridstore.exception.ProductChangedException;
import com.gridstore.model.Product;
import com.gridstore.model.ProductForm;
import com.gridstore.repository.ProductRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

@Service
public class AdminProductService {
    private final ProductRepository repository;

    public AdminProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public Product getProduct(int id) {
        return repository.findById(id);
    }

    public void addProduct(ProductForm form) {
        Product product = form.toProduct();
        repository.insert(product);
    }

    public void updateProduct(int id, ProductForm form) {
        Product current = repository.findById(id);
        if (current == null || current.getCategory() != form.getCategory()) {
            throw new ProductChangedException("This form is out of date. Check the product list.");
        }
        form.setId(id);
        if (!repository.update(form.toProduct())) {
            throw new ProductChangedException("This product has changed. Open it again before saving.");
        }
    }

    public void deleteProduct(int id, long revision) {
        try {
            if (!repository.delete(id, revision)) {
                throw new ProductChangedException("The product changed. Check the current product list.");
            }
        } catch (DataIntegrityViolationException error) {
            throw new IllegalStateException("This product is in an order. Set its stock to zero to stop selling it.");
        }
    }
}
