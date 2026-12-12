package com.gridstore.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class MenuController {
    @GetMapping("/login")
    public String showLogin() {
        return "login";
    }

    @GetMapping("/")
    public String showHome(HttpServletRequest request) {
        if (request.isUserInRole("ADMIN")) {
            return "redirect:/admin";
        }
        if (request.isUserInRole("WORKER")) {
            return "redirect:/worker";
        }
        return "redirect:/client";
    }

    @GetMapping("/client")
    public String showClientMenu(Model model) {
        model.addAttribute("title", "Customer Menu");
        model.addAttribute("role", "client");
        return "menu";
    }

    @GetMapping("/worker")
    public String showWorkerMenu(Model model) {
        model.addAttribute("title", "Employee Menu");
        model.addAttribute("role", "worker");
        return "menu";
    }

    @GetMapping("/admin")
    public String showAdminMenu(Model model) {
        model.addAttribute("title", "Admin Menu");
        model.addAttribute("role", "admin");
        return "menu";
    }
}
