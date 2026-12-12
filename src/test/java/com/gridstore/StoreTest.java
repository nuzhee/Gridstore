package com.gridstore;

import com.gridstore.model.BoardFormFactor;
import com.gridstore.model.Category;
import com.gridstore.model.MemoryKit;
import com.gridstore.model.Motherboard;
import com.gridstore.model.OrderData;
import com.gridstore.model.PcBuild;
import com.gridstore.model.Processor;
import com.gridstore.model.Product;
import com.gridstore.service.BuildService;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StoreTest {
    private final BuildService builds = new BuildService(null);
    private final Processor intel = new Processor(1, 0, "Intel", "i5", BigDecimal.TEN, 1, "LGA1700");
    private final Motherboard board = new Motherboard(2, 0, "MSI", "B760", BigDecimal.TEN, 1,
            "LGA1700", "DDR4", BoardFormFactor.ATX, 4, 128);
    private final MemoryKit ddr4 = new MemoryKit(3, 0, "Kingston", "A", BigDecimal.TEN, 1, "DDR4", 16, 2, 3200);
    private final MemoryKit ddr5 = new MemoryKit(4, 0, "Kingston", "B", BigDecimal.TEN, 1, "DDR5", 16, 2, 5200);
    private final List<Product> available = List.of(intel, board, ddr4, ddr5);

    @Test
    void cpuAndRamNeedTheSameAvailableBoardInEitherOrder() {
        PcBuild build = new PcBuild();
        build.select(intel);
        assertFalse(builds.fitsBuild(build, ddr5, available));
        assertTrue(builds.fitsBuild(build, ddr4, available));
        assertFalse(builds.fitsBuild(build, ddr4, List.of(intel, ddr4)));
        assertNull(build.get(Category.RAM));
        assertNull(build.get(Category.MOTHERBOARD));

        PcBuild memoryFirst = new PcBuild();
        memoryFirst.select(ddr5);
        assertFalse(builds.fitsBuild(memoryFirst, intel, available));
        Motherboard newBoard = new Motherboard(5, 0, "MSI", "B760 DDR5", BigDecimal.TEN, 1,
                "LGA1700", "DDR5", BoardFormFactor.ATX, 4, 128);
        assertTrue(builds.fitsBuild(memoryFirst, intel, List.of(intel, newBoard, ddr5)));
    }

    @Test
    void unknownMemoryLimitsBlockBothFilterAndCart() {
        PcBuild build = new PcBuild();
        build.select(intel);
        build.select(ddr4);
        Motherboard incomplete = new Motherboard(6, 0, "MSI", "Test", BigDecimal.TEN, 1, "LGA1700", "DDR4");
        assertFalse(builds.fitsBuild(build, incomplete, available));
        build.select(incomplete);
        assertFalse(build.getIssues().isEmpty());
        assertTrue(builds.fitsBuild(build, board, available));
    }

    @Test
    void pricesAllowTrailingZerosButNeverRound() {
        assertEquals(new BigDecimal("100.00"), Product.validatePrice(new BigDecimal("100.000")));
        assertThrows(IllegalArgumentException.class, () -> Product.validatePrice(new BigDecimal("100.001")));
        assertThrows(IllegalArgumentException.class, () -> Product.validatePrice(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () -> Product.validatePrice(new BigDecimal("10000000000")));
    }

    @Test
    void orderTimeUsesBishkekEvenAcrossMidnight() {
        OrderData order = new OrderData();
        order.setCreatedAt(OffsetDateTime.parse("2026-12-12T19:07:07.797708Z"));
        assertEquals("13.12.2026 01:07", order.getFormattedCreatedAt());
    }
}
