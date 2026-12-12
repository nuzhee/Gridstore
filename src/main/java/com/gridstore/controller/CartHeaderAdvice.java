package com.gridstore.controller;

import com.gridstore.model.OrderItem;
import com.gridstore.service.Cart;
import com.gridstore.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.Map;

@ControllerAdvice(assignableTypes = {CatalogController.class, MenuController.class,
        BuildController.class, CustomerOrderController.class})
public class CartHeaderAdvice {
    private final Cart cart;
    private final ProductService products;

    public CartHeaderAdvice(Cart cart, ProductService products) {
        this.cart = cart;
        this.products = products;
    }

    @ModelAttribute
    public void addCartSummary(HttpServletRequest request, Model model) {
        if (!request.isUserInRole("CLIENT") || !"GET".equals(request.getMethod())) {
            return;
        }

        Map<Integer, Integer> quantities = cart.getQuantities();
        List<OrderItem> items = List.of();
        if (!quantities.isEmpty()) {
            items = cart.createOrderItems(quantities, products.getProducts());
        }

        model.addAttribute("cartCount", OrderItem.count(items));
        model.addAttribute("cartTotal", OrderItem.total(items));
    }
}
