package com.gridstore.controller;

import com.gridstore.service.OrderService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.security.Principal;

@Controller
public class CustomerOrderController {
    private final OrderService service;

    public CustomerOrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping("/client/orders")
    public String showOrders(Principal customer, Model model) {
        model.addAttribute("orders", service.getCustomerOrders(customer.getName()));
        model.addAttribute("employee", false);
        return "worker-orders";
    }
}
