package com.gridstore.controller;

import com.gridstore.model.CatalogFilter;
import com.gridstore.model.Category;
import com.gridstore.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.math.BigDecimal;
import java.util.List;

@Controller
public class CatalogController {
    private final ProductService service;

    public CatalogController(ProductService service) {
        this.service = service;
    }

    @GetMapping("/catalog")
    public String showCatalog(@ModelAttribute("filter") CatalogFilter filter, BindingResult errors,
                              Model model, HttpServletRequest request) {
        String filterError = getFilterError(filter, errors);
        if (filterError == null) {
            model.addAttribute("products", service.getCatalog(filter));
        } else {
            model.addAttribute("products", List.of());
            model.addAttribute("filterError", filterError);
        }
        model.addAttribute("categories", Category.values());
        model.addAttribute("activeFilters", filter.toQueryParameters());
        model.addAttribute("customer", request.isUserInRole("CLIENT"));
        model.addAttribute("signedIn", request.getUserPrincipal() != null);
        return "catalog";
    }

    private String getFilterError(CatalogFilter filter, BindingResult errors) {
        if (errors.hasErrors()) {
            return "Check the filter values and try again.";
        }
        BigDecimal minPrice = filter.getMinPrice();
        BigDecimal maxPrice = filter.getMaxPrice();
        if ((minPrice != null && minPrice.signum() < 0) || (maxPrice != null && maxPrice.signum() < 0)) {
            return "Prices must be zero or greater.";
        }
        if (minPrice != null && maxPrice != null && minPrice.compareTo(maxPrice) > 0) {
            return "Minimum price cannot exceed maximum price.";
        }
        return null;
    }
}
