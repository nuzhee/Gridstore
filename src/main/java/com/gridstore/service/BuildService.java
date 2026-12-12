package com.gridstore.service;

import com.gridstore.model.Category;
import com.gridstore.model.BuildCheck;
import com.gridstore.model.PcBuild;
import com.gridstore.model.Product;
import com.gridstore.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class BuildService {
    public record Selection(PcBuild build, String error) {}

    private final ProductRepository repository;

    public BuildService(ProductRepository repository) {
        this.repository = repository;
    }

    public List<Product> getProducts() {
        return repository.findAll(null);
    }

    public PcBuild getBuild(List<Integer> ids) {
        Selection selection = getSelection(ids);
        if (selection.error() != null) {
            throw new IllegalArgumentException(selection.error());
        }
        return selection.build();
    }

    public Selection getSelection(List<Integer> ids) {
        Map<Integer, Product> products = repository.findByIds(ids);
        PcBuild build = new PcBuild();
        String error = null;
        for (Integer id : ids) {
            if (id == null || id == 0) {
                continue;
            }
            Product product = products.get(id);
            if (product == null) {
                error = "A selected part is no longer in the catalog. Choose a replacement.";
            } else if (build.get(product.getCategory()) != null) {
                error = "Choose one product per slot.";
            } else {
                build.select(product);
            }
        }
        return new Selection(build, error);
    }

    public boolean fitsBuild(PcBuild build, Product product, List<Product> available) {
        PcBuild preview = build.withPart(product);
        Category category = product.getCategory();
        if (!passesChecks(preview, category)) {
            return false;
        }
        if (category == Category.GPU || category == Category.PSU) {
            return true;
        }

        // CPU and RAM must work with the same board, even when chosen before it.
        if (preview.get(Category.MOTHERBOARD) != null) {
            return fitsBoard(preview, available);
        }
        for (Product board : available) {
            if (board.getCategory() == Category.MOTHERBOARD && fitsBoard(preview.withPart(board), available)) {
                return true;
            }
        }
        return false;
    }

    private boolean fitsBoard(PcBuild build, List<Product> available) {
        return passesChecks(build, Category.MOTHERBOARD)
                && hasMatch(build, Category.CPU, available)
                && hasMatch(build, Category.RAM, available);
    }

    private boolean hasMatch(PcBuild build, Category category, List<Product> available) {
        if (build.get(category) != null) {
            return passesChecks(build, category);
        }
        for (Product part : available) {
            if (part.getCategory() == category && passesChecks(build.withPart(part), category)) {
                return true;
            }
        }
        return false;
    }

    private boolean passesChecks(PcBuild build, Category category) {
        for (BuildCheck check : build.getChecks(category)) {
            if (check.blocksBuild()) {
                return false;
            }
        }
        return true;
    }
}
