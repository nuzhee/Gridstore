package com.gridstore.controller;

import com.gridstore.exception.ProductChangedException;
import com.gridstore.model.BoardFormFactor;
import com.gridstore.model.Category;
import com.gridstore.model.Product;
import com.gridstore.model.ProductForm;
import com.gridstore.service.AdminProductService;
import com.gridstore.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;

@Controller
@RequestMapping("/admin/products")
public class AdminProductController {
    private final ProductService service;
    private final AdminProductService admin;

    public AdminProductController(ProductService service, AdminProductService admin) {
        this.service = service;
        this.admin = admin;
    }

    @GetMapping
    public String showProducts(@RequestParam(name = "search", defaultValue = "") String search, Model model) {
        String query = search.strip();
        model.addAttribute("products", service.getAdminProducts(query));
        model.addAttribute("search", query);
        model.addAttribute("categories", Category.values());
        return "admin-products";
    }

    @GetMapping("/new")
    public String showNewProduct(@RequestParam(name = "category", defaultValue = "CPU") Category category, Model model) {
        ProductForm form = new ProductForm();
        form.setCategory(category);
        model.addAttribute("form", form);
        return showForm(model, "/admin/products/new", "Add Product");
    }

    @GetMapping("/{id}/edit")
    public String showEditProduct(@PathVariable("id") int id,
                                  @RequestParam(name = "search", defaultValue = "") String search, Model model) {
        Product product = admin.getProduct(id);
        if (product == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found.");
        }
        ProductForm form = new ProductForm();
        form.load(product);
        model.addAttribute("form", form);
        model.addAttribute("search", search.strip());
        return showForm(model, "/admin/products/" + id + "/edit", "Edit Product");
    }

    @PostMapping("/new")
    public String addProduct(@ModelAttribute("form") ProductForm form, BindingResult errors, Model model) {
        if (!errors.hasErrors()) {
            try {
                admin.addProduct(form);
                return "redirect:/admin/products";
            } catch (IllegalArgumentException error) {
                model.addAttribute("error", error.getMessage());
            }
        }
        return showForm(model, "/admin/products/new", "Add Product");
    }

    @PostMapping("/{id}/edit")
    public String saveProduct(@PathVariable("id") int id, @ModelAttribute("form") ProductForm form,
                              BindingResult errors, @RequestParam(name = "search", defaultValue = "") String search,
                              Model model, RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                admin.updateProduct(id, form);
                return redirectToProducts(search, redirect);
            } catch (ProductChangedException error) {
                redirect.addFlashAttribute("error", error.getMessage());
                return redirectToProducts(search, redirect);
            } catch (IllegalArgumentException error) {
                model.addAttribute("error", error.getMessage());
            }
        }
        model.addAttribute("search", search.strip());
        return showForm(model, "/admin/products/" + id + "/edit", "Edit Product");
    }

    @PostMapping("/{id}/delete")
    public String deleteProduct(@PathVariable("id") int id, @RequestParam("revision") long revision,
                                @RequestParam(name = "search", defaultValue = "") String search,
                                RedirectAttributes redirect) {
        try {
            admin.deleteProduct(id, revision);
        } catch (ProductChangedException | IllegalStateException error) {
            redirect.addFlashAttribute("error", error.getMessage());
        }
        return redirectToProducts(search, redirect);
    }

    private String redirectToProducts(String search, RedirectAttributes redirect) {
        String query = search.strip();
        if (!query.isEmpty()) {
            redirect.addAttribute("search", query);
        }
        return "redirect:/admin/products";
    }

    private String showForm(Model model, String action, String title) {
        model.addAttribute("action", action);
        model.addAttribute("title", title);
        model.addAttribute("formFactors", BoardFormFactor.values());
        return "admin-product-form";
    }

    @PostMapping("/{id}/price")
    public String updatePrice(@PathVariable("id") int id, @RequestParam("revision") long revision,
                              @RequestParam("price") BigDecimal price,
                              @RequestParam(name = "search", defaultValue = "") String search,
                              Model model, RedirectAttributes redirect) {
        try {
            service.updatePrice(id, revision, price);
            return redirectToProducts(search, redirect);
        } catch (ProductChangedException error) {
            redirect.addFlashAttribute("error", error.getMessage());
            return redirectToProducts(search, redirect);
        } catch (IllegalArgumentException error) {
            model.addAttribute("error", error.getMessage());
            return showProducts(search, model);
        }
    }
}
