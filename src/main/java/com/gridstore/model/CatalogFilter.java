package com.gridstore.model;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

public class CatalogFilter {
    public enum Sort {
        PRICE_ASC, PRICE_DESC, NAME_ASC
    }

    private Category category;
    private String search = "";
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private boolean inStock;
    private Sort sort;

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public String getSearch() {
        return search;
    }

    public void setSearch(String search) {
        this.search = search == null ? "" : search.strip();
    }

    public BigDecimal getMinPrice() {
        return minPrice;
    }

    public void setMinPrice(BigDecimal minPrice) {
        this.minPrice = minPrice;
    }

    public BigDecimal getMaxPrice() {
        return maxPrice;
    }

    public void setMaxPrice(BigDecimal maxPrice) {
        this.maxPrice = maxPrice;
    }

    public boolean isInStock() {
        return inStock;
    }

    public void setInStock(boolean inStock) {
        this.inStock = inStock;
    }

    public Sort getSort() {
        return sort;
    }

    public void setSort(Sort sort) {
        this.sort = sort;
    }

    public Map<String, Object> toQueryParameters() {
        Map<String, Object> parameters = new LinkedHashMap<>();
        if (category != null) {
            parameters.put("category", category.name());
        }
        if (!search.isEmpty()) {
            parameters.put("search", search);
        }
        if (minPrice != null) {
            parameters.put("minPrice", minPrice);
        }
        if (maxPrice != null) {
            parameters.put("maxPrice", maxPrice);
        }
        if (inStock) {
            parameters.put("inStock", true);
        }
        if (sort != null) {
            parameters.put("sort", sort.name());
        }
        return parameters;
    }
}
