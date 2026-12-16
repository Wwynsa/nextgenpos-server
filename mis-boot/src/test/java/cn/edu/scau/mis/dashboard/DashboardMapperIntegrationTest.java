package cn.edu.scau.mis.dashboard;

import cn.edu.scau.mis.dashboard.service.DashboardService;
import cn.edu.scau.mis.dashboard.vo.CategoryQuantityVO;
import cn.edu.scau.mis.dashboard.vo.CategorySalesVO;
import cn.edu.scau.mis.dashboard.vo.MonthlySalesVO;
import cn.edu.scau.mis.entity.Category;
import cn.edu.scau.mis.entity.Product;
import cn.edu.scau.mis.mapper.CategoryMapper;
import cn.edu.scau.mis.mapper.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Rollback
class DashboardMapperIntegrationTest {

    @Autowired
    private DashboardService dashboardService;
    @Autowired
    private CategoryMapper categoryMapper;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Product beverage;
    private Product snack;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM sale");
        jdbcTemplate.update("DELETE FROM product WHERE item_id LIKE 'DASH-TEST-%'");
        jdbcTemplate.update("DELETE FROM category WHERE code LIKE 'DASH-TEST-%'");

        Category beverageCategory = createCategory("DASH-TEST-BEV", "统计饮料");
        Category snackCategory = createCategory("DASH-TEST-SNK", "统计零食");
        beverage = createProduct(beverageCategory.getId(), "DASH-TEST-P1", "统计饮料A", "10.00");
        snack = createProduct(snackCategory.getId(), "DASH-TEST-P2", "统计零食B", "5.00");

        createPaidSale("DASH-TEST-001", beverage, 2, LocalDateTime.of(2025, 1, 15, 10, 0));
        createPaidSale("DASH-TEST-002", beverage, 1, LocalDateTime.of(2025, 2, 10, 10, 0));
        createPaidSale("DASH-TEST-003", snack, 3, LocalDateTime.of(2025, 2, 20, 10, 0));
        createPendingSale("DASH-TEST-PENDING", beverage, 99, LocalDateTime.of(2025, 2, 12, 10, 0));
    }

    @Test
    void shouldAggregateCategorySalesAmountForPaidOrdersOnly() {
        List<CategorySalesVO> result = dashboardService.categorySales(
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 31)
        );

        assertEquals(1, result.size());
        assertEquals("统计饮料", result.get(0).getCategoryName());
        assertEquals(0, new BigDecimal("20.00").compareTo(result.get(0).getSalesAmount()));
    }

    @Test
    void shouldAggregateMonthlySalesAndFillTwelveMonths() {
        List<MonthlySalesVO> result = dashboardService.yearlySales(2025);

        assertEquals(12, result.size());
        assertEquals(0, new BigDecimal("20.00").compareTo(result.get(0).getSalesAmount()));
        assertEquals(0, new BigDecimal("25.00").compareTo(result.get(1).getSalesAmount()));
        assertEquals(0, BigDecimal.ZERO.compareTo(result.get(2).getSalesAmount()));
    }

    @Test
    void shouldAggregateMonthlyQuantityByCategory() {
        List<CategoryQuantityVO> result = dashboardService.monthlyCategoryQuantity("2025-02");

        assertEquals(2, result.size());
        assertEquals("统计零食", result.get(0).getCategoryName());
        assertEquals(3L, result.get(0).getQuantity());
        assertEquals("统计饮料", result.get(1).getCategoryName());
        assertEquals(1L, result.get(1).getQuantity());
    }

    private Category createCategory(String code, String name) {
        Category category = new Category();
        category.setCode(code);
        category.setName(name);
        category.setSortOrder(999);
        category.setStatus(1);
        categoryMapper.insert(category);
        return category;
    }

    private Product createProduct(Long categoryId, String itemId, String name, String price) {
        Product product = new Product();
        product.setCategoryId(categoryId);
        product.setItemId(itemId);
        product.setName(name);
        product.setDescription("仪表盘测试商品");
        product.setPrice(new BigDecimal(price));
        product.setStock(100);
        product.setUnit("件");
        product.setStatus(1);
        productMapper.insert(product);
        return product;
    }

    private void createPaidSale(
            String saleNo,
            Product product,
            int quantity,
            LocalDateTime paidAt
    ) {
        BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(quantity));
        Long saleId = createSale(saleNo, total, "PAID", paidAt.minusHours(1));
        createSaleItem(saleId, product, quantity);
        jdbcTemplate.update("""
                        INSERT INTO payment
                            (sale_id, method, payment_no, amount, tendered, change_amount, created_at)
                        VALUES (?, 'CASH', ?, ?, ?, 0, ?)
                        """,
                saleId, "CASH-" + saleNo, total, total, paidAt
        );
    }

    private void createPendingSale(
            String saleNo,
            Product product,
            int quantity,
            LocalDateTime createdAt
    ) {
        BigDecimal total = product.getPrice().multiply(BigDecimal.valueOf(quantity));
        Long saleId = createSale(saleNo, total, "PENDING", createdAt);
        createSaleItem(saleId, product, quantity);
    }

    private Long createSale(String saleNo, BigDecimal total, String status, LocalDateTime createdAt) {
        jdbcTemplate.update("""
                        INSERT INTO sale (sale_no, total_amount, status, created_at)
                        VALUES (?, ?, ?, ?)
                        """,
                saleNo, total, status, createdAt
        );
        return jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
    }

    private void createSaleItem(Long saleId, Product product, int quantity) {
        jdbcTemplate.update("""
                        INSERT INTO sale_item
                            (sale_id, product_id, product_name, price, quantity, subtotal)
                        VALUES (?, ?, ?, ?, ?, ?)
                        """,
                saleId,
                product.getId(),
                product.getName(),
                product.getPrice(),
                quantity,
                product.getPrice().multiply(BigDecimal.valueOf(quantity))
        );
    }
}
