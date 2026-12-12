package com.gridstore.controller;

import com.gridstore.model.Order;
import com.gridstore.service.OrderService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class WorkerOrderController {
    private final OrderService service;

    public WorkerOrderController(OrderService service) {
        this.service = service;
    }

    @GetMapping("/worker/orders")
    public String showOrders(Model model) {
        model.addAttribute("orders", service.getOrders());
        model.addAttribute("employee", true);
        return "worker-orders";
    }

    @GetMapping("/worker/orders/{id}")
    public String showOrder(@PathVariable("id") int id, Model model) {
        Order order = service.getOrder(id);
        if (order == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found.");
        }
        model.addAttribute("order", order);
        return "order-details";
    }

    @PostMapping("/worker/orders/{id}/status")
    public String updateStatus(@PathVariable("id") int id, @RequestParam("status") String status,
                               RedirectAttributes redirect) {
        if (!service.advanceStatus(id, status)) {
            redirect.addFlashAttribute("error", "The order status changed or cannot be updated.");
        }
        return "redirect:/worker/orders";
    }
}
