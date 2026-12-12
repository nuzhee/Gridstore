package com.gridstore;

import com.gridstore.controller.CartController;
import com.gridstore.exception.OutOfStockException;
import com.gridstore.model.BoardFormFactor;
import com.gridstore.model.CatalogFilter;
import com.gridstore.model.Category;
import com.gridstore.model.CpuCooler;
import com.gridstore.model.GraphicsCard;
import com.gridstore.model.MemoryKit;
import com.gridstore.model.Motherboard;
import com.gridstore.model.OrderItem;
import com.gridstore.model.PcBuild;
import com.gridstore.model.PcCase;
import com.gridstore.model.PowerSupply;
import com.gridstore.model.Processor;
import com.gridstore.model.Product;
import com.gridstore.model.ProductData;
import com.gridstore.model.ProductForm;
import com.gridstore.model.StorageDrive;
import com.gridstore.repository.JdbcOrderRepository;
import com.gridstore.repository.JdbcProductRepository;
import com.gridstore.repository.ProductRepository;
import com.gridstore.service.BuildService;
import com.gridstore.service.Cart;
import com.gridstore.service.Database;
import com.gridstore.service.OrderService;
import com.gridstore.service.ProductService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.support.JdbcTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class StoreIntegrationTest {
    private static final String TEST_CUSTOMER = "test-customer";

    @Configuration
    @EnableTransactionManagement
    @Import({JdbcProductRepository.class, JdbcOrderRepository.class, ProductService.class, BuildService.class,
            OrderService.class})
    static class TestConfiguration {
        @Bean
        JdbcTemplate jdbcTemplate(DataSource dataSource) {
            return new JdbcTemplate(dataSource);
        }

        @Bean
        JdbcTransactionManager transactionManager(DataSource dataSource) {
            return new JdbcTransactionManager(dataSource);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static Product find(List<Product> catalog, String model) {
        for (Product product : catalog) {
            if (product.getModel().startsWith(model)) {
                return product;
            }
        }
        throw new AssertionError("Missing product: " + model);
    }

    private static void checkCatalogWrites(TransactionTemplate transaction, ProductRepository products,
                                           List<Product> catalog) {
        transaction.executeWithoutResult(status -> {
            for (Product original : catalog) {
                ProductForm form = new ProductForm();
                form.load(original);
                int copyId = products.insert(form.toProduct());
                Product copy = products.findById(copyId);
                check(copy.getSpecifications().equals(original.getSpecifications()), "Specifications lost on insert");
                check(products.update(copy), "Current edit was rejected");
                Product updated = products.findById(copyId);
                check(updated.getRevision() == copy.getRevision() + 1, "Revision did not advance");
                check(updated.getSpecifications().equals(copy.getSpecifications()), "Specifications lost on update");
                check(!products.update(copy), "Stale edit was accepted");
                check(products.findById(copyId).getRevision() == updated.getRevision(), "Stale edit changed the row");
                if (original.getCategory() == Category.CPU) {
                    BigDecimal price = new BigDecimal("4500.00");
                    check(products.updatePrice(copyId, updated.getRevision(), price), "Price edit failed");
                    Product repriced = products.findById(copyId);
                    check(repriced.getPrice().equals(price), "Price was not saved");
                    check(!products.delete(copyId, updated.getRevision()), "Stale delete was accepted");
                    check(products.delete(copyId, repriced.getRevision()), "Product was not deleted");
                    check(products.findById(copyId) == null, "Deleted product still found");
                }
            }
            status.setRollbackOnly();
        });
        check(products.findAll(null).size() == catalog.size(), "Catalog writes escaped outer transaction");
    }

    private static void checkBuildRefresh(TransactionTemplate transaction, JdbcTemplate jdbcTemplate,
                                          ProductRepository products, BuildService builds, List<Product> catalog) {
        Processor processor = (Processor) find(catalog, "Core i5-12400F");
        Product motherboard = find(catalog, "PRO B760M-P DDR4");
        Product memory = find(catalog, "FURY Beast KF432");
        List<Integer> ids = List.of(processor.getId(), motherboard.getId(), memory.getId());
        transaction.executeWithoutResult(status -> {
            check(products.update(new Processor(processor.getId(), processor.getRevision(), processor.getBrand(),
                    processor.getModel(), processor.getPrice(), processor.getStock(), "AM5")), "CPU edit failed");
            PcBuild changedBuild = builds.getBuild(ids);
            Processor changedProcessor = (Processor) changedBuild.get(Category.CPU);
            check(changedProcessor.getSocket().equals("AM5"), "Edited socket was not loaded");
            check(!changedBuild.getIssues().isEmpty(), "Incompatible CPU was accepted after the update");

            check(products.update(new Processor(changedProcessor.getId(), changedProcessor.getRevision(), changedProcessor.getBrand(),
                    changedProcessor.getModel(), changedProcessor.getPrice(), changedProcessor.getStock(), "LGA 1700")),
                    "CPU socket was not restored");
            String sql = "UPDATE public.motherboards SET memory_type = ? WHERE product_id = ?";
            jdbcTemplate.update(sql, "DDR 4", motherboard.getId());

            PcBuild build = builds.getBuild(ids);
            Processor currentProcessor = (Processor) build.get(Category.CPU);
            Motherboard currentBoard = (Motherboard) build.get(Category.MOTHERBOARD);
            check(currentProcessor.getSocket().equals("LGA 1700"), "Edited socket was not loaded");
            check(currentBoard.getMemoryType().equals("DDR 4"), "Direct database edit was not loaded");
            check(build.getIssues().isEmpty(), "Spaces in socket or memory code changed compatibility");
            status.setRollbackOnly();
        });
    }

    private static void checkBuildHardware(List<Product> catalog) {
        Processor cpu = (Processor) find(catalog, "Core i5-12400F");
        Motherboard board = (Motherboard) find(catalog, "PRO B760M-P DDR4");
        MemoryKit memory = (MemoryKit) find(catalog, "FURY Beast KF432C16BBK2/32");
        GraphicsCard graphics = (GraphicsCard) find(catalog, "GeForce RTX 5070 Ti");
        PowerSupply smallPower = (PowerSupply) find(catalog, "MAG A550BN");
        PowerSupply largePower = (PowerSupply) find(catalog, "MAG A750GL PCIE5");
        PcCase compactCase = (PcCase) find(catalog, "MAG FORGE M100A");
        PcCase largeCase = (PcCase) find(catalog, "MAG FORGE 320R AIRFLOW");

        PcBuild build = new PcBuild();
        build.select(cpu);
        build.select(board);
        build.select(memory);
        check(build.getIssues().isEmpty(), "A CPU, board and memory kit can still be purchased together");
        check(memory.getModuleCount() == 2 && memory.getCapacityGb() == 32 && memory.getRatedSpeed() == 3200,
                "New DDR4 kit specifications are incorrect");

        build.select(graphics);
        build.select(smallPower);
        build.select(compactCase);
        List<String> issues = build.getIssues();
        check(issues.size() == 2, "Expected a GPU length problem and a power problem");
        check(issues.get(0).contains("303 mm") && issues.get(0).contains("300 mm"), "Wrong GPU clearance");
        check(issues.get(1).contains("550 W") && issues.get(1).contains("750 W")
                && issues.get(1).contains("16-pin"), "Power or connector check failed");

        build.select(largePower);
        Motherboard atxBoard = new Motherboard(board.getId(), board.getRevision(), board.getBrand(), board.getModel(),
                board.getPrice(), board.getStock(), board.getSocket(), board.getMemoryType(), BoardFormFactor.ATX, 4, 128,
                board.getStorageConnections());
        build.select(atxBoard);
        check(build.getIssues().size() == 2, "Compact case must reject ATX and the long GPU");
        build.select(largeCase);
        check(build.getIssues().isEmpty(), "Compatible large case or 750 W PSU was rejected");

        PowerSupply wrongConnectors = new PowerSupply(0, 0, "Test", "750W PSU", BigDecimal.ONE, 1, 750, "SFX", 2, 0);
        build.select(wrongConnectors);
        check(build.getIssues().size() == 2, "Adequate wattage must not hide a connector or PSU form-factor mismatch");
        build.select(largePower);

        MemoryKit tooLarge = new MemoryKit(0, 0, "Test", "Large DDR4 kit", BigDecimal.ONE, 1, "DDR4", 256, 4, 3200);
        build.select(tooLarge);
        check(build.getIssues().size() == 1 && build.getIssues().getFirst().contains("256 GB"), "RAM capacity limit missed");
        MemoryKit tooManyModules = new MemoryKit(0, 0, "Test", "Six-module kit", BigDecimal.ONE, 1, "DDR4", 48, 6, 3200);
        build.select(tooManyModules);
        check(build.getIssues().size() == 1 && build.getIssues().getFirst().contains("6 slots"), "RAM slot limit missed");
        build.select(memory);
        check(build.getIssues().isEmpty(), "A build with all six compatible parts was rejected");

        CpuCooler incompatible = new CpuCooler(0, 0, "Test", "AM4 cooler", BigDecimal.ONE, 1, "AM4", 155);
        build.select(incompatible);
        check(build.getIssues().size() == 1 && build.getIssues().getFirst().contains("LGA1700"),
                "Incompatible cooler was accepted");
        CpuCooler cooler = (CpuCooler) find(catalog, "AK400");
        build.select(cooler);
        check(cooler.getHeightMm() == 155 && cooler.supportsSocket("LGA 1700"), "Starter cooler specifications");
        StorageDrive drive = (StorageDrive) find(catalog, "990 EVO Plus");
        build.select(drive);
        check(drive.getCapacityGb() == 1000 && drive.getDriveType().equals("SSD"), "Starter drive specifications");
        check(build.getParts().size() == 8 && build.getIssues().isEmpty(), "Compatible eight-part build rejected");
    }

    private static void restoreLegacyLayout(Connection connection) throws SQLException {
        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE TEMP TABLE old_specs AS SELECT id, socket, memory_type, capacity_gb FROM public.product_catalog");
            statement.execute("DROP VIEW public.product_catalog");
            statement.execute("ALTER TABLE public.products ADD COLUMN socket text, ADD COLUMN memory_type text, ADD COLUMN capacity_gb integer");
            statement.execute("UPDATE public.products p SET socket = s.socket, memory_type = s.memory_type, capacity_gb = s.capacity_gb FROM old_specs s WHERE p.id = s.id");
            statement.execute("DROP TABLE public.processors, public.motherboards, public.memory_kits");
            connection.commit();
        } catch (SQLException error) {
            connection.rollback();
            throw error;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private static void setProductStock(Connection connection, int productId, int stock) throws SQLException {
        String sql = "UPDATE public.products SET stock = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, stock);
            statement.setInt(2, productId);
            statement.executeUpdate();
        }
    }

    private static void checkCartReview(Cart cart, ProductData product, int quantity) {
        int id = product.getId();
        String name = product.getBrand() + " " + product.getModel();
        OrderItem original = new OrderItem(id, name, new BigDecimal("100.0"), quantity);
        OrderItem samePrice = new OrderItem(id, name, new BigDecimal("100.00"), quantity);
        OrderItem changedPrice = new OrderItem(id, name, new BigDecimal("110.00"), quantity);
        check(original.equals(samePrice) && original.hashCode() == samePrice.hashCode(),
                "Equivalent prices produced different order items");

        var quantities = cart.getQuantities();
        UUID key = cart.review(quantities, List.of(original));
        check(key != null && key.equals(cart.review(quantities, List.of(samePrice))),
                "Equivalent price changed the checkout key");
        UUID newKey = cart.review(quantities, List.of(changedPrice));
        check(newKey != null && !newKey.equals(key), "Changed price kept the old checkout key");
    }

    private static void checkRepeatedCheckout(ProductRepository products, OrderService orders) {
        Product memory = find(products.findAll(Category.RAM), "FURY Beast KF432");
        OrderItem item = new OrderItem(memory.getId(), memory.getName(), memory.getPrice(), 1);
        List<OrderItem> items = List.of(item);
        UUID checkoutKey = UUID.randomUUID();

        int firstOrderId = orders.placeOrder(checkoutKey, items, TEST_CUSTOMER);
        int repeatedOrderId = orders.placeOrder(checkoutKey, items, TEST_CUSTOMER);
        check(firstOrderId == repeatedOrderId, "Retry returned a different order number");
        Product afterCheckout = products.findById(memory.getId());
        check(afterCheckout.getStock() == memory.getStock() - 1, "Checkout retry changed stock twice");
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "GRIDSTORE_TEST_PASSWORD", matches = ".+")
    void storeWithPostgres() throws Exception {
        runStoreTest(Integer.parseInt(System.getenv().getOrDefault("GRIDSTORE_TEST_PORT", "5432")));
    }

    public static void main(String[] args) throws Exception {
        runStoreTest(Integer.parseInt(args[0]));
    }

    private static void runStoreTest(int port) throws Exception {
        String url = "jdbc:postgresql://127.0.0.1:" + port + "/gridstore_test";
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                url, "gridstore_test", System.getenv("GRIDSTORE_TEST_PASSWORD"));
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(DataSource.class, () -> dataSource);
            context.register(TestConfiguration.class);
            context.refresh();
            checkStore(context, dataSource);
        }
    }

    private static void checkStore(AnnotationConfigApplicationContext context, DataSource dataSource) throws Exception {
        JdbcTemplate jdbcTemplate = context.getBean(JdbcTemplate.class);
        ProductRepository products = context.getBean(ProductRepository.class);
        ProductService productService = context.getBean(ProductService.class);
        BuildService builds = context.getBean(BuildService.class);
        OrderService orders = context.getBean(OrderService.class);
        TransactionTemplate transaction = new TransactionTemplate(context.getBean(JdbcTransactionManager.class));
        int orderId;
        List<Product> purchased;
        try (Connection connection = dataSource.getConnection(); var sql = connection.createStatement()) {
            // Only run against a fresh test database.
            try (var result = sql.executeQuery("SELECT to_regclass('public.products') IS NULL")) {
                result.next();
                check(result.getBoolean(1), "Test database already contains a catalog");
            }
            Database.initialize(connection);
            jdbcTemplate.update("INSERT INTO public.store_users (username, password_hash, role) VALUES (?, 'unused', 'ROLE_CLIENT')",
                    TEST_CUSTOMER);
            List<Product> catalog = products.findAll(null);
            check(catalog.size() == 26, "Expected 26 starter products");
            CatalogFilter filter = new CatalogFilter();
            filter.setSearch("am5 CPU");
            check(productService.getCatalog(filter).size() == 2, "CPU category and socket search failed");
            check(productService.getAdminProducts("ssd").size() == 2, "Admin drive type search failed");
            check(productService.getAdminProducts("MSI motherboard ddr5").size() == 2, "Board search failed");
            check(products.findAll(Category.COOLER).size() == 3 && products.findAll(Category.STORAGE).size() == 3,
                    "The coolers or drives are missing from the catalog filter");
            check(find(catalog, "Ryzen 5 7600").getStock() == 10, "Starter processor stock was not increased");
            PcBuild expandedBuild = new PcBuild();
            for (String model : List.of("Ryzen 7 7700", "PRO B650-S WIFI", "FURY Beast KF552C40BBK2-16", "PULSE Radeon RX 7600",
                    "MAG A650BN", "MAG FORGE 112R", "AG400", "MX500 CT500MX500SSD1")) {
                expandedBuild.select(find(catalog, model));
            }
            check(expandedBuild.getParts().size() == 8 && expandedBuild.getIssues().isEmpty(),
                    "New catalog products should make a compatible build");
            checkCatalogWrites(transaction, products, catalog);
            checkBuildRefresh(transaction, jdbcTemplate, products, builds, catalog);
            checkBuildHardware(catalog);

            Cart cart = new Cart(orders);
            CartController cartController = new CartController(productService, cart);
            ProductData firstProduct = productService.getProducts().getFirst();
            int firstId = firstProduct.getId();
            var redirect = new RedirectAttributesModelMap();
            cartController.addProduct(firstId, 1, new CatalogFilter(), redirect);
            cartController.updateQuantity(firstId, 2, redirect);
            check(cart.getQuantities().getOrDefault(firstId, 0) == 2, "Cart quantity did not change");
            checkCartReview(cart, firstProduct, 2);
            cartController.removeProduct(firstId);
            check(cart.getQuantities().isEmpty(), "Removed product stayed in the cart");

            PcBuild build = new PcBuild();
            build.select(find(catalog, "Core i5-12400F"));
            build.select(find(catalog, "PRO B760M-P DDR4"));
            build.select(find(catalog, "FURY Beast KF432"));
            check(build.getIssues().isEmpty(), "Intel DDR4 build rejected");
            build.select(find(catalog, "Ryzen 5 7600"));
            check(build.getIssues().size() == 1, "CPU socket mismatch missed");
            build.select(find(catalog, "PRO B650M-P"));
            check(build.getIssues().size() == 1, "DDR4 mismatch missed");
            try {
                cart.addBuild(build);
                throw new AssertionError("Incompatible build entered cart");
            } catch (IllegalStateException expected) {
                check(cart.getQuantities().isEmpty(), "Rejected build changed cart");
            }
            build.select(find(catalog, "FURY Beast KF556"));
            build.select(find(catalog, "GeForce RTX 5070 Ti"));
            build.select(find(catalog, "MAG A750GL PCIE5"));
            build.select(find(catalog, "MAG FORGE 320R AIRFLOW"));
            build.select(find(catalog, "AK400"));
            build.select(find(catalog, "990 EVO Plus"));
            purchased = build.getParts();
            cart.addBuild(build);
            ExtendedModelMap cartView = new ExtendedModelMap();
            cartController.showCart(cartView);
            UUID checkoutKey = (UUID) cartView.get("checkoutKey");
            BigDecimal total = (BigDecimal) cartView.get("total");
            check(checkoutKey != null && cart.getQuantities().size() == 8 && build.getTotal().compareTo(total) == 0,
                    "Cart contents or total incorrect");
            // Make the last item in lock order unavailable after the quote.
            Product last = purchased.stream().max(Comparator.comparingInt(Product::getId)).orElseThrow();
            setProductStock(connection, last.getId(), 0);
            try {
                cart.checkout(checkoutKey, TEST_CUSTOMER);
                throw new AssertionError("Checkout oversold a part");
            } catch (OutOfStockException expected) {
                check(expected.getMessage().contains("available 0"), "Checkout did not report available stock");
                cartController.showCart(cartView);
                check(cartView.get("checkoutKey") == null, "Sold-out cart still offers checkout");
                for (Product part : purchased) {
                    if (part != last) check(products.findById(part.getId()).getStock() == part.getStock(), "Partial sale");
                }
                check(cart.getQuantities().size() == purchased.size(), "Failed checkout cleared cart");
                try (var rows = sql.executeQuery("SELECT count(*) FROM public.orders")) {
                    rows.next();
                    check(rows.getInt(1) == 0, "Failed checkout left an order");
                }
            }
            setProductStock(connection, last.getId(), last.getStock());
            cartController.showCart(cartView);
            orderId = cart.checkout((UUID) cartView.get("checkoutKey"), TEST_CUSTOMER);
            check(cart.getQuantities().isEmpty(), "Paid cart still contains items");
            check(orders.getCustomerOrders(TEST_CUSTOMER).getFirst().getId() == orderId, "Order missing from history");

            // Reproduce a purchase on the old catalog before the app upgrades it.
            sql.executeUpdate("UPDATE public.products SET brand='Grid', model='Core I6', price=11000 WHERE model='Core i5-12400F OEM'");
            Product oldCpu = find(products.findAll(Category.CPU), "Core I6");
            OrderItem oldItem = new OrderItem(oldCpu.getId(), oldCpu.getName(), oldCpu.getPrice(), 1);
            int oldOrder = orders.placeOrder(UUID.randomUUID(), List.of(oldItem), null);
            List<Product> beforeMigration = products.findAll(null);
            restoreLegacyLayout(connection);
            Database.initialize(connection);
            for (Product before : beforeMigration) {
                Product after = products.findById(before.getId());
                check(after.getSpecifications().equals(before.getSpecifications()), "Migration changed specifications");
                check(after.getStock() == before.getStock(), "Migration changed stock");
            }
            Product upgraded = products.findById(oldCpu.getId());
            check(upgraded.getName().equals("Intel Core i5-12400F OEM") && upgraded.getStock() == oldCpu.getStock() - 1
                    && upgraded.getPrice().intValueExact() == 11999, "Legacy product upgrade failed");
            OrderItem receipt = orders.getOrder(oldOrder).getItems().getFirst();
            check(receipt.getProductName().equals("Grid Core I6") && receipt.getUnitPrice().intValueExact() == 11000,
                    "Legacy receipt changed");
        }
        try (Connection next = dataSource.getConnection()) {
            Database.initialize(next);
            check(products.findAll(null).size() == 26, "Restart duplicated catalog");
            var items = orders.getOrder(orderId).getItems();
            check(items.size() == purchased.size(), "Order lost on reconnect");
            for (Product part : purchased) {
                check(products.findById(part.getId()).getStock() == part.getStock() - 1, "Stock incorrect after reconnect");
                check(items.stream().anyMatch(item -> item.getProductId() == part.getId() && item.getQuantity() == 1
                        && item.getProductName().equals(part.getName()) && item.getUnitPrice().equals(part.getPrice())),
                        "Incorrect receipt line");
            }
            checkRepeatedCheckout(products, orders);
        }
        System.out.println("PASS: catalog, build compatibility, web cart, checkout rollback, order history, migration, checkout retry");
    }
}
