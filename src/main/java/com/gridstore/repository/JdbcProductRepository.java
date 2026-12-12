package com.gridstore.repository;

import com.gridstore.model.BoardFormFactor;
import com.gridstore.model.Category;
import com.gridstore.model.CpuCooler;
import com.gridstore.model.GraphicsCard;
import com.gridstore.model.MemoryKit;
import com.gridstore.model.Motherboard;
import com.gridstore.model.PcCase;
import com.gridstore.model.PowerSupply;
import com.gridstore.model.Processor;
import com.gridstore.model.Product;
import com.gridstore.model.ProductData;
import com.gridstore.model.StorageDrive;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.SqlArrayValue;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class JdbcProductRepository implements ProductRepository {
    private final JdbcTemplate jdbcTemplate;

    public JdbcProductRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<Product> findAll(Category category) {
        if (category == null) {
            String sql = "SELECT * FROM public.product_catalog ORDER BY category_code, brand, model, id";
            return jdbcTemplate.query(sql, this::readProduct);
        }

        String sql = """
                SELECT *
                FROM public.product_catalog
                WHERE category_code = ?
                ORDER BY category_code, brand, model, id
                """;
        return jdbcTemplate.query(sql, this::readProduct, category.name());
    }

    @Override
    public List<ProductData> findSummaries() {
        String sql = "SELECT id, brand, model, price, stock, revision FROM public.products ORDER BY id";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(ProductData.class));
    }

    @Override
    public Product findById(int id) {
        String sql = "SELECT * FROM public.product_catalog WHERE id = ?";
        List<Product> products = jdbcTemplate.query(sql, this::readProduct, id);
        if (products.isEmpty()) {
            return null;
        }
        return products.getFirst();
    }

    @Override
    public Map<Integer, Product> findByIds(Collection<Integer> ids) {
        Map<Integer, Product> productsById = new HashMap<>();
        if (!ids.isEmpty()) {
            String sql = "SELECT * FROM public.product_catalog WHERE id = ANY (?)";
            List<Product> products = jdbcTemplate.query(sql, this::readProduct, new SqlArrayValue("integer", ids.toArray()));
            for (Product product : products) {
                productsById.put(product.getId(), product);
            }
        }
        return productsById;
    }

    @Override
    @Transactional(propagation = Propagation.NESTED)
    public int insert(Product product) {
        String sql = """
                INSERT INTO public.products (category_code, brand, model, price, stock)
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """;
        int id = jdbcTemplate.queryForObject(sql, Integer.class, product.getCategory().name(),
                product.getBrand(), product.getModel(), product.getPrice(), product.getStock());
        insertSpecifications(id, product);
        return id;
    }

    @Override
    @Transactional(propagation = Propagation.NESTED)
    public boolean update(Product product) {
        String lockSql = "SELECT category_code FROM public.products WHERE id = ? AND revision = ? FOR UPDATE";
        int id = product.getId();
        List<String> categories = jdbcTemplate.queryForList(lockSql, String.class, id, product.getRevision());
        if (categories.isEmpty()) {
            return false;
        }

        Category previousCategory = Category.valueOf(categories.getFirst());
        deleteSpecifications(id, previousCategory);

        String sql = """
                UPDATE public.products
                SET category_code = ?,
                    brand = ?,
                    model = ?,
                    price = ?,
                    stock = ?,
                    revision = revision + 1
                WHERE id = ?
                """;
        jdbcTemplate.update(sql, product.getCategory().name(), product.getBrand(), product.getModel(),
                product.getPrice(), product.getStock(), id);
        insertSpecifications(id, product);
        return true;
    }

    @Override
    public boolean updatePrice(int id, long revision, BigDecimal price) {
        String sql = "UPDATE public.products SET price = ?, revision = revision + 1 WHERE id = ? AND revision = ?";
        return jdbcTemplate.update(sql, price, id, revision) == 1;
    }

    @Override
    public boolean delete(int id, long revision) {
        String sql = "DELETE FROM public.products WHERE id = ? AND revision = ?";
        return jdbcTemplate.update(sql, id, revision) == 1;
    }

    @Override
    public ProductData findForUpdate(int id) {
        String sql = "SELECT id, brand, model, price, stock, revision FROM public.products WHERE id = ? FOR UPDATE";
        List<ProductData> products = jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(ProductData.class), id);
        if (products.isEmpty()) {
            return null;
        }
        return products.getFirst();
    }

    @Override
    public void decreaseStock(int id, int quantity) {
        String sql = "UPDATE public.products SET stock = stock - ?, revision = revision + 1 WHERE id = ?";
        jdbcTemplate.update(sql, quantity, id);
    }

    private void deleteSpecifications(int id, Category category) {
        String sql = switch (category) {
            case CPU -> "DELETE FROM public.processors WHERE product_id = ?";
            case MOTHERBOARD -> "DELETE FROM public.motherboards WHERE product_id = ?";
            case RAM -> "DELETE FROM public.memory_kits WHERE product_id = ?";
            case GPU -> "DELETE FROM public.graphics_cards WHERE product_id = ?";
            case PSU -> "DELETE FROM public.power_supplies WHERE product_id = ?";
            case CASE -> "DELETE FROM public.pc_cases WHERE product_id = ?";
            case COOLER -> "DELETE FROM public.cpu_coolers WHERE product_id = ?";
            case STORAGE -> "DELETE FROM public.storage_drives WHERE product_id = ?";
        };
        jdbcTemplate.update(sql, id);
    }

    private void insertSpecifications(int id, Product product) {
        switch (product.getCategory()) {
            case CPU: {
                Processor processor = (Processor) product;
                String sql = "INSERT INTO public.processors (product_id, socket) VALUES (?, ?)";
                jdbcTemplate.update(sql, id, processor.getSocket());
                break;
            }
            case MOTHERBOARD: {
                Motherboard motherboard = (Motherboard) product;
                String formFactor = null;
                if (motherboard.getFormFactor() != null) {
                    formFactor = motherboard.getFormFactor().name();
                }
                String sql = """
                        INSERT INTO public.motherboards (
                            product_id, socket, memory_type, form_factor, memory_slots, max_memory_gb, storage_connections
                        )
                        VALUES (?, ?, ?, ?, ?, ?, ?)
                        """;
                jdbcTemplate.update(sql, id, motherboard.getSocket(), motherboard.getMemoryType(), formFactor,
                        motherboard.getMemorySlots(), motherboard.getMaxMemoryGb(), motherboard.getStorageConnections());
                break;
            }
            case RAM: {
                MemoryKit memory = (MemoryKit) product;
                String sql = """
                        INSERT INTO public.memory_kits (product_id, memory_type, capacity_gb, module_count, rated_speed)
                        VALUES (?, ?, ?, ?, ?)
                        """;
                jdbcTemplate.update(sql, id, memory.getMemoryType(), memory.getCapacityGb(), memory.getModuleCount(),
                        memory.getRatedSpeed());
                break;
            }
            case GPU: {
                GraphicsCard card = (GraphicsCard) product;
                String sql = """
                        INSERT INTO public.graphics_cards (
                            product_id, video_memory_gb, length_mm, recommended_psu_watts,
                            eight_pin_connectors, sixteen_pin_connectors
                        )
                        VALUES (?, ?, ?, ?, ?, ?)
                        """;
                jdbcTemplate.update(sql, id, card.getVideoMemoryGb(), card.getLengthMm(), card.getRecommendedPsuWatts(),
                        card.getEightPinConnectors(), card.getSixteenPinConnectors());
                break;
            }
            case PSU: {
                PowerSupply power = (PowerSupply) product;
                String sql = """
                        INSERT INTO public.power_supplies (
                            product_id, watts, form_factor, eight_pin_connectors, sixteen_pin_connectors
                        )
                        VALUES (?, ?, ?, ?, ?)
                        """;
                jdbcTemplate.update(sql, id, power.getWatts(), power.getFormFactor(), power.getEightPinConnectors(),
                        power.getSixteenPinConnectors());
                break;
            }
            case CASE: {
                PcCase pcCase = (PcCase) product;
                List<String> formFactors = new ArrayList<>();
                for (BoardFormFactor formFactor : pcCase.getBoardFormFactors()) {
                    formFactors.add(formFactor.name());
                }
                String sql = """
                        INSERT INTO public.pc_cases (
                            product_id, board_form_factors, psu_form_factor, max_gpu_length_mm,
                            max_cooler_height_mm, drive_bays
                        )
                        VALUES (?, ?, ?, ?, ?, ?)
                        """;
                jdbcTemplate.update(sql, id, new SqlArrayValue("text", formFactors.toArray()), pcCase.getPsuFormFactor(),
                        pcCase.getMaxGpuLengthMm(), pcCase.getMaxCoolerHeightMm(), pcCase.getDriveBays());
                break;
            }
            case COOLER: {
                CpuCooler cooler = (CpuCooler) product;
                String sql = "INSERT INTO public.cpu_coolers (product_id, supported_sockets, height_mm) VALUES (?, ?, ?)";
                jdbcTemplate.update(sql, id, cooler.getSupportedSockets(), cooler.getHeightMm());
                break;
            }
            case STORAGE: {
                StorageDrive drive = (StorageDrive) product;
                String sql = """
                        INSERT INTO public.storage_drives (product_id, drive_type, capacity_gb, interface_type, form_factor)
                        VALUES (?, ?, ?, ?, ?)
                        """;
                jdbcTemplate.update(sql, id, drive.getDriveType(), drive.getCapacityGb(), drive.getInterfaceType(),
                        drive.getFormFactor());
                break;
            }
            default:
                throw new IllegalArgumentException("Unknown product category: " + product.getCategory());
        }
    }

    private Product readProduct(ResultSet rows, int rowNumber) throws SQLException {
        int id = rows.getInt("id");
        long revision = rows.getLong("revision");
        String brand = rows.getString("brand");
        String model = rows.getString("model");
        BigDecimal price = rows.getBigDecimal("price");
        int stock = rows.getInt("stock");
        String socket = rows.getString("socket");
        String memoryType = rows.getString("memory_type");
        String categoryCode = rows.getString("category_code");
        Category category = Category.valueOf(categoryCode);

        switch (category) {
            case CPU:
                return new Processor(id, revision, brand, model, price, stock, socket);
            case MOTHERBOARD: {
                BoardFormFactor formFactor = null;
                String code = rows.getString("board_form_factor");
                if (code != null) {
                    formFactor = BoardFormFactor.valueOf(code);
                }
                Integer memorySlots = rows.getObject("memory_slots", Integer.class);
                Integer maxMemoryGb = rows.getObject("max_memory_gb", Integer.class);
                return new Motherboard(id, revision, brand, model, price, stock, socket, memoryType,
                        formFactor, memorySlots, maxMemoryGb, rows.getString("storage_connections"));
            }
            case RAM: {
                int capacityGb = rows.getInt("capacity_gb");
                Integer moduleCount = rows.getObject("module_count", Integer.class);
                Integer ratedSpeed = rows.getObject("rated_speed", Integer.class);
                return new MemoryKit(id, revision, brand, model, price, stock, memoryType,
                        capacityGb, moduleCount, ratedSpeed);
            }
            case GPU: {
                int videoMemoryGb = rows.getInt("video_memory_gb");
                int lengthMm = rows.getInt("gpu_length_mm");
                int recommendedPsuWatts = rows.getInt("recommended_psu_watts");
                int eightPinConnectors = rows.getInt("gpu_eight_pin");
                int sixteenPinConnectors = rows.getInt("gpu_sixteen_pin");
                return new GraphicsCard(id, revision, brand, model, price, stock, videoMemoryGb,
                        lengthMm, recommendedPsuWatts, eightPinConnectors, sixteenPinConnectors);
            }
            case PSU: {
                int watts = rows.getInt("psu_watts");
                String formFactor = rows.getString("psu_form_factor");
                int eightPinConnectors = rows.getInt("psu_eight_pin");
                int sixteenPinConnectors = rows.getInt("psu_sixteen_pin");
                return new PowerSupply(id, revision, brand, model, price, stock, watts, formFactor,
                        eightPinConnectors, sixteenPinConnectors);
            }
            case CASE: {
                List<BoardFormFactor> formFactors = readBoardFormFactors(rows);
                String psuFormFactor = rows.getString("case_psu_form_factor");
                int maxGpuLengthMm = rows.getInt("max_gpu_length_mm");
                return new PcCase(id, revision, brand, model, price, stock, formFactors, psuFormFactor, maxGpuLengthMm,
                        rows.getObject("max_cooler_height_mm", Integer.class), rows.getString("drive_bays"));
            }
            case COOLER: {
                String supportedSockets = rows.getString("supported_sockets");
                int heightMm = rows.getInt("cooler_height_mm");
                return new CpuCooler(id, revision, brand, model, price, stock, supportedSockets, heightMm);
            }
            case STORAGE: {
                String driveType = rows.getString("drive_type");
                int capacityGb = rows.getInt("drive_capacity_gb");
                String interfaceType = rows.getString("drive_interface");
                String formFactor = rows.getString("drive_form_factor");
                return new StorageDrive(id, revision, brand, model, price, stock, driveType, capacityGb,
                        interfaceType, formFactor);
            }
            default:
                throw new SQLException("Unknown product category: " + category);
        }
    }

    private List<BoardFormFactor> readBoardFormFactors(ResultSet rows) throws SQLException {
        List<BoardFormFactor> formFactors = new ArrayList<>();
        Array formFactorArray = rows.getArray("board_form_factors");
        if (formFactorArray == null) {
            throw new SQLException("No specifications found for case #" + rows.getInt("id") + ".");
        }
        try {
            String[] codes = (String[]) formFactorArray.getArray();
            for (String code : codes) {
                formFactors.add(BoardFormFactor.valueOf(code));
            }
        } finally {
            formFactorArray.free();
        }
        return formFactors;
    }
}
