package com.gridstore.controller;

import com.gridstore.exception.OutOfStockException;
import com.gridstore.model.Category;
import com.gridstore.model.PcBuild;
import com.gridstore.model.Product;
import com.gridstore.service.BuildChat;
import com.gridstore.service.BuildService;
import com.gridstore.service.Cart;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Controller
@RequestMapping("/client/build")
public class BuildController {
    private static final String DRAFT_ATTRIBUTE = "pcBuildDraft";

    private record Draft(List<Integer> ids, boolean compatible) {}

    private final BuildService service;
    private final Cart cart;
    private final BuildChat chat;

    public BuildController(BuildService service, Cart cart, BuildChat chat) {
        this.service = service;
        this.cart = cart;
        this.chat = chat;
    }

    @GetMapping
    public String showBuild(@RequestParam(name = "partIds", required = false) List<Integer> ids,
                            @RequestParam(name = "compatible", required = false) Boolean compatible,
                            HttpSession session, Model model) {
        Draft saved = (Draft) session.getAttribute(DRAFT_ATTRIBUTE);
        List<Integer> partIds = ids != null ? ids : saved != null ? saved.ids() : List.of();
        boolean compatibleOnly = compatible != null ? compatible : saved != null && saved.compatible();
        BuildService.Selection selection = service.getSelection(partIds);
        PcBuild build = selection.build();
        saveDraft(session, build.getParts().stream().map(Product::getId).toList(), compatibleOnly);
        if (selection.error() != null && !model.containsAttribute("error")) {
            model.addAttribute("error", selection.error());
        }

        Map<Category, List<Product>> choices = new EnumMap<>(Category.class);
        Map<Integer, Integer> availableQuantities = new HashMap<>();
        Set<Category> availableChoices = EnumSet.noneOf(Category.class);
        Set<Integer> incompatibleSelections = new HashSet<>();
        for (Category category : Category.values()) {
            choices.put(category, new ArrayList<>());
        }
        List<Product> catalog = service.getProducts();
        List<Product> availableParts = new ArrayList<>();
        for (Product product : catalog) {
            int available = cart.getAvailableQuantity(product.getId(), product.getStock());
            availableQuantities.put(product.getId(), available);
            if (available > 0) {
                availableParts.add(product);
            }
        }
        for (Product product : catalog) {
            Category category = product.getCategory();
            Product selected = build.get(category);
            boolean isSelected = selected != null && selected.getId() == product.getId();
            boolean fits = !compatibleOnly || service.fitsBuild(build, product, availableParts);
            if (!fits && !isSelected) {
                continue;
            }
            choices.get(category).add(product);
            if (!fits) {
                incompatibleSelections.add(product.getId());
            } else if (availableQuantities.get(product.getId()) > 0) {
                availableChoices.add(category);
            }
        }

        List<String> issues = build.getIssues();
        if (compatibleOnly && build.get(Category.MOTHERBOARD) == null && !availableChoices.contains(Category.MOTHERBOARD)) {
            issues.add("No available motherboard fits this selection. Clear a choice or try a different processor or memory kit.");
        }
        for (Product part : build.getParts()) {
            if (part.getStock() > 0 && cart.getAvailableQuantity(part.getId(), part.getStock()) == 0) {
                issues.add("All available units of " + part.getName() + " are already in your cart.");
            }
        }
        model.addAttribute("choices", choices);
        model.addAttribute("availableQuantities", availableQuantities);
        model.addAttribute("availableChoices", availableChoices);
        model.addAttribute("incompatibleSelections", incompatibleSelections);
        model.addAttribute("build", build);
        model.addAttribute("issues", issues);
        model.addAttribute("compatible", compatibleOnly);
        model.addAttribute("aiConfigured", chat.isConfigured());
        model.addAttribute("chatMessages", chat.getMessages());
        return "build";
    }

    @PostMapping("/check")
    public String checkBuild(@RequestParam(name = "partIds", required = false) List<Integer> ids,
                             @RequestParam(name = "compatible", defaultValue = "false") boolean compatible,
                             @RequestParam(name = "question", defaultValue = "") String question,
                             HttpSession session, RedirectAttributes redirect) {
        saveDraft(session, ids, compatible);
        if (!question.isBlank()) {
            redirect.addFlashAttribute("aiQuestion", question);
        }
        return "redirect:/client/build";
    }

    @PostMapping("/ask")
    public String askAi(@RequestParam(name = "partIds", required = false) List<Integer> ids,
                        @RequestParam(name = "compatible", defaultValue = "false") boolean compatible,
                        @RequestParam(name = "question", defaultValue = "") String question,
                        HttpSession session, RedirectAttributes redirect) {
        List<Integer> partIds = ids == null ? List.of() : ids;
        saveDraft(session, partIds, compatible);
        String text = question.strip();
        if (text.isEmpty() || text.length() > 600) {
            redirect.addFlashAttribute("aiError", "Enter a message between 1 and 600 characters.");
            return "redirect:/client/build#ai-chat";
        }

        try {
            PcBuild build = service.getBuild(partIds);
            chat.send(text, build);
            return "redirect:/client/build#chat-latest";
        } catch (IllegalArgumentException | IllegalStateException error) {
            redirect.addFlashAttribute("aiQuestion", text);
            redirect.addFlashAttribute("aiError", error.getMessage());
            return "redirect:/client/build#ai-chat";
        }
    }

    @PostMapping("/clear-chat")
    public String clearChat(@RequestParam(name = "partIds", required = false) List<Integer> ids,
                            @RequestParam(name = "compatible", defaultValue = "false") boolean compatible,
                            HttpSession session) {
        saveDraft(session, ids, compatible);
        chat.clear();
        return "redirect:/client/build#ai-chat";
    }

    @PostMapping("/cart")
    public String addBuild(@RequestParam("partIds") List<Integer> ids,
                           @RequestParam(name = "compatible", defaultValue = "false") boolean compatible,
                           HttpSession session, RedirectAttributes redirect) {
        saveDraft(session, ids, compatible);
        try {
            PcBuild build = service.getBuild(ids);
            cart.addBuild(build);
            return "redirect:/client/cart";
        } catch (OutOfStockException | IllegalArgumentException | IllegalStateException error) {
            redirect.addFlashAttribute("error", error.getMessage());
            return "redirect:/client/build";
        }
    }

    private void saveDraft(HttpSession session, List<Integer> ids, boolean compatible) {
        List<Integer> partIds = ids == null ? List.of() : ids.stream().filter(id -> id != null && id != 0).toList();
        session.setAttribute(DRAFT_ATTRIBUTE, new Draft(partIds, compatible));
    }
}
