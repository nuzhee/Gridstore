package com.gridstore.controller;

import com.gridstore.exception.OutOfStockException;
import com.gridstore.exception.ProductChangedException;
import com.gridstore.model.CatalogFilter;
import com.gridstore.model.OrderItem;
import com.gridstore.model.ProductData;
import com.gridstore.service.Cart;
import com.gridstore.service.ProductService;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.TransactionException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Controller
@RequestMapping("/client/cart")
public class CartController {
    private final ProductService service;
    private final Cart cart;

    public CartController(ProductService service, Cart cart) {
        this.service = service;
        this.cart = cart;
    }

    @GetMapping
    public String showCart(Model model) {
        Map<Integer, Integer> quantities = cart.getQuantities();
        List<ProductData> products = new ArrayList<>();
        List<Integer> unavailableIds = new ArrayList<>(quantities.keySet());
        boolean enoughStock = true;

        for (ProductData product : service.getProducts()) {
            int quantity = quantities.getOrDefault(product.getId(), 0);
            if (quantity > 0) {
                if (quantity > product.getStock()) {
                    enoughStock = false;
                }
                products.add(product);
                unavailableIds.remove(Integer.valueOf(product.getId()));
            }
        }

        List<OrderItem> items = cart.createOrderItems(quantities, products);
        BigDecimal total = OrderItem.total(items);
        model.addAttribute("products", products);
        model.addAttribute("quantities", quantities);
        model.addAttribute("unavailableIds", unavailableIds);
        model.addAttribute("total", total);
        model.addAttribute("cartCount", OrderItem.count(items));
        model.addAttribute("cartTotal", total);
        model.addAttribute("checkoutKey", enoughStock ? cart.review(quantities, items) : null);
        return "cart";
    }

    @PostMapping("/{id}/quantity")
    public String updateQuantity(@PathVariable("id") int id,
                                 @RequestParam("quantity") int quantity,
                                 RedirectAttributes redirect) {
        for (ProductData product : service.getProducts()) {
            if (product.getId() == id) {
                try {
                    cart.update(product, quantity);
                } catch (OutOfStockException | IllegalStateException error) {
                    redirect.addFlashAttribute("error", error.getMessage());
                }
                return "redirect:/client/cart";
            }
        }

        redirect.addFlashAttribute("error", "This product is no longer available.");
        return "redirect:/client/cart";
    }

    @PostMapping("/{id}/add")
    public String addProduct(@PathVariable("id") int id,
                             @RequestParam("quantity") int quantity,
                             @ModelAttribute("filter") CatalogFilter filter,
                             RedirectAttributes redirect) {
        redirect.addAllAttributes(filter.toQueryParameters());

        for (ProductData product : service.getProducts()) {
            if (product.getId() == id) {
                try {
                    cart.add(product, quantity);
                    redirect.addFlashAttribute("success", "Added to cart: " + quantity + " × " + product.getModel());
                    return "redirect:/catalog";
                } catch (OutOfStockException | IllegalStateException error) {
                    redirect.addFlashAttribute("error", error.getMessage());
                    return "redirect:/catalog";
                }
            }
        }

        redirect.addFlashAttribute("error", "Product not found.");
        return "redirect:/catalog";
    }

    @PostMapping("/{id}/remove")
    public String removeProduct(@PathVariable("id") int id) {
        cart.remove(id);
        return "redirect:/client/cart";
    }

    @PostMapping("/checkout")
    public String checkout(@RequestParam("checkoutKey") UUID checkoutKey, Principal customer,
                           RedirectAttributes redirect) {
        try {
            int orderId = cart.checkout(checkoutKey, customer.getName());
            redirect.addFlashAttribute("orderId", orderId);
        } catch (OutOfStockException error) {
            redirect.addFlashAttribute("error", error.getMessage() + " Adjust the quantity or remove the item.");
        } catch (ProductChangedException error) {
            redirect.addFlashAttribute("error", error.getMessage() + " Review the cart again.");
        } catch (IllegalStateException error) {
            redirect.addFlashAttribute("error", error.getMessage());
        } catch (DataAccessException | TransactionException error) {
            redirect.addFlashAttribute("error", "Could not place the order. Please try again.");
        }
        return "redirect:/client/cart";
    }
}
