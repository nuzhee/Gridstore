package com.gridstore.service;

import com.gridstore.exception.ProductChangedException;
import com.gridstore.model.CatalogFilter;
import com.gridstore.model.Product;
import com.gridstore.model.ProductData;
import com.gridstore.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class ProductService {
    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<ProductData> getProducts() {
        return repository.findSummaries();
    }

    public List<Product> getAdminProducts(String search) {
        CatalogFilter filter = new CatalogFilter();
        filter.setSearch(search);
        filter.setSort(CatalogFilter.Sort.NAME_ASC);
        return getCatalog(filter);
    }

    public List<Product> getCatalog(CatalogFilter filter) {
        List<Product> products = repository.findAll(filter.getCategory());

        String[] searchWords = searchWords(filter.getSearch());
        BigDecimal minPrice = filter.getMinPrice();
        BigDecimal maxPrice = filter.getMaxPrice();
        List<Product> results = new ArrayList<>();
        for (Product product : products) {
            if (filter.isInStock() && product.getStock() == 0) {
                continue;
            }
            BigDecimal price = product.getPrice();
            if (minPrice != null && price.compareTo(minPrice) < 0) {
                continue;
            }
            if (maxPrice != null && price.compareTo(maxPrice) > 0) {
                continue;
            }
            if (matchesSearch(product, searchWords)) {
                results.add(product);
            }
        }

        if (filter.getSort() == CatalogFilter.Sort.PRICE_ASC) {
            results.sort(Comparator.comparing(Product::getPrice));
        } else if (filter.getSort() == CatalogFilter.Sort.PRICE_DESC) {
            results.sort(Comparator.comparing(Product::getPrice).reversed());
        } else if (filter.getSort() == CatalogFilter.Sort.NAME_ASC) {
            results.sort(Comparator.comparing(Product::getName, String.CASE_INSENSITIVE_ORDER));
        }
        return results;
    }

    private String[] searchWords(String search) {
        String query = search.strip().toLowerCase(Locale.ROOT);
        return query.replaceAll("cpu\\s+cooler", "cooler").split("\\s+");
    }

    private boolean matchesSearch(Product product, String[] searchWords) {
        String text = product.getName() + " " + product.getCategory().getLabel() + " "
                + product.getCategory().getSlotLabel() + " " + product.getSpecifications();
        text = text.toLowerCase(Locale.ROOT);
        for (String word : searchWords) {
            if (word.equals("cpu") || word.equals("gpu") || word.equals("ram") || word.equals("psu")) {
                if (!product.getCategory().name().equalsIgnoreCase(word)) {
                    return false;
                }
            } else if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }

    public void updatePrice(int id, long revision, BigDecimal price) {
        if (!repository.updatePrice(id, revision, Product.validatePrice(price))) {
            throw new ProductChangedException("The product changed. Check the current price and try again.");
        }
    }
}
