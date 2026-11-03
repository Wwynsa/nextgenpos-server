package cn.edu.scau.mis;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.dto.CreateSaleDTO;
import cn.edu.scau.mis.dto.CreateSaleItemDTO;
import cn.edu.scau.mis.dto.SaleVO;
import cn.edu.scau.mis.entity.Payment;
import cn.edu.scau.mis.entity.Product;
import cn.edu.scau.mis.entity.Sale;
import cn.edu.scau.mis.entity.SaleItem;
import cn.edu.scau.mis.mapper.PaymentMapper;
import cn.edu.scau.mis.mapper.ProductMapper;
import cn.edu.scau.mis.mapper.SaleItemMapper;
import cn.edu.scau.mis.mapper.SaleMapper;
import cn.edu.scau.mis.service.SaleService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class SaleServiceTest {

    @Autowired
    private SaleService saleService;
    @Autowired
    private SaleMapper saleMapper;
    @Autowired
    private SaleItemMapper saleItemMapper;
    @Autowired
    private PaymentMapper paymentMapper;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Product productA;
    private Product productB;
    private Product lowStockProduct;

    @BeforeEach
    void setUp() {
        cleanTestData();
        productA = createProduct("SALE-TEST-A", "测试饮料A", "12.34", 10);
        productB = createProduct("SALE-TEST-B", "测试零食B", "2.10", 5);
        lowStockProduct = createProduct("SALE-TEST-LOW", "仅一件库存", "9.99", 1);
    }

    @AfterEach
    void tearDown() {
        cleanTestData();
    }

    @Test
    void shouldCompleteCashCheckoutAndPersistThreeTables() {
        CreateSaleDTO request = request(List.of(item(productA.getId(), 2)), "100.00");

        SaleVO result = saleService.createSale(request);

        assertEquals("PAID", result.getStatus());
        assertEquals(new BigDecimal("24.68"), result.getTotalAmount());
        assertEquals(new BigDecimal("100.00"), result.getCashTendered());
        assertEquals(new BigDecimal("75.32"), result.getChangeAmount());
        assertEquals(1, count("sale"));
        assertEquals(1, count("sale_item"));
        assertEquals(1, count("payment"));

        Sale sale = saleMapper.selectById(result.getSaleId());
        assertEquals(result.getSaleNo(), sale.getSaleNo());
        assertEquals(new BigDecimal("24.68"), sale.getTotalAmount());
        Payment payment = paymentMapper.selectOne(Wrappers.lambdaQuery(Payment.class)
                .eq(Payment::getSaleId, result.getSaleId()));
        assertEquals("CASH", payment.getMethod());
        assertEquals(new BigDecimal("75.32"), payment.getChangeAmount());
        assertEquals(8, productMapper.selectById(productA.getId()).getStock());

        // 修改商品名称和价格后，销售明细仍保留下单时快照。
        Product changed = new Product();
        changed.setId(productA.getId());
        changed.setName("改名后的商品");
        changed.setPrice(new BigDecimal("99.00"));
        productMapper.updateById(changed);

        SaleVO reloaded = saleService.getById(result.getSaleId());
        assertEquals("测试饮料A", reloaded.getItems().get(0).getProductName());
        assertEquals(new BigDecimal("12.34"), reloaded.getItems().get(0).getPrice());
    }

    @Test
    void shouldRollbackWhenStockIsInsufficient() {
        CreateSaleDTO request = request(List.of(item(productA.getId(), 10),
                item(lowStockProduct.getId(), 2)), "200.00");

        BusinessException error = assertThrows(BusinessException.class,
                () -> saleService.createSale(request));

        assertEquals(409, error.getCode());
        assertTrue(error.getMessage().contains("商品库存不足"));
        assertNoSaleData();
        assertEquals(10, productMapper.selectById(productA.getId()).getStock());
        assertEquals(1, productMapper.selectById(lowStockProduct.getId()).getStock());
    }

    @Test
    void shouldRejectInsufficientCashWithoutWritingData() {
        CreateSaleDTO request = request(List.of(item(productA.getId(), 1)), "10.00");

        BusinessException error = assertThrows(BusinessException.class,
                () -> saleService.createSale(request));

        assertTrue(error.getMessage().contains("实收金额不足"));
        assertNoSaleData();
        assertEquals(10, productMapper.selectById(productA.getId()).getStock());
    }

    @Test
    void shouldRejectMissingProductWithoutWritingData() {
        CreateSaleDTO request = request(List.of(item(999_999_999L, 1)), "100.00");

        BusinessException error = assertThrows(BusinessException.class,
                () -> saleService.createSale(request));

        assertTrue(error.getMessage().contains("商品不存在"));
        assertNoSaleData();
    }

    @Test
    void shouldRejectNonPositiveQuantityBeforeWritingData() {
        CreateSaleDTO request = request(List.of(item(productA.getId(), 0)), "100.00");

        BusinessException error = assertThrows(BusinessException.class,
                () -> saleService.createSale(request));

        assertTrue(error.getMessage().contains("正整数"));
        assertNoSaleData();
        assertEquals(10, productMapper.selectById(productA.getId()).getStock());
    }

    @Test
    void shouldCalculateMixedItemsWithExactMoneyAndDeductEachStock() {
        CreateSaleDTO request = request(List.of(
                item(productA.getId(), 2),
                item(productB.getId(), 3)
        ), "50.00");

        SaleVO result = saleService.createSale(request);

        assertEquals(new BigDecimal("30.98"), result.getTotalAmount());
        assertEquals(new BigDecimal("19.02"), result.getChangeAmount());
        assertEquals(2, result.getItems().size());
        assertEquals(new BigDecimal("24.68"), result.getItems().get(0).getSubtotal());
        assertEquals(new BigDecimal("6.30"), result.getItems().get(1).getSubtotal());
        List<SaleItem> saleItems = saleItemMapper.selectList(Wrappers.lambdaQuery(SaleItem.class)
                .eq(SaleItem::getSaleId, result.getSaleId())
                .orderByAsc(SaleItem::getId));
        assertEquals(2, saleItems.size());
        assertEquals(8, productMapper.selectById(productA.getId()).getStock());
        assertEquals(2, productMapper.selectById(productB.getId()).getStock());
    }

    private Product createProduct(String itemId, String name, String price, int stock) {
        Product product = new Product();
        product.setCategoryId(1L);
        product.setItemId(itemId);
        product.setName(name);
        product.setDescription("销售测试商品");
        product.setPrice(new BigDecimal(price));
        product.setStock(stock);
        product.setUnit("件");
        product.setStatus(1);
        productMapper.insert(product);
        return product;
    }

    private CreateSaleItemDTO item(Long productId, int quantity) {
        CreateSaleItemDTO item = new CreateSaleItemDTO();
        item.setProductId(productId);
        item.setQuantity(quantity);
        return item;
    }

    private CreateSaleDTO request(List<CreateSaleItemDTO> items, String cashTendered) {
        CreateSaleDTO request = new CreateSaleDTO();
        request.setItems(items);
        request.setCashTendered(new BigDecimal(cashTendered));
        return request;
    }

    private void assertNoSaleData() {
        assertEquals(0, count("sale"));
        assertEquals(0, count("sale_item"));
        assertEquals(0, count("payment"));
    }

    private int count(String table) {
        Integer value = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return value == null ? 0 : value;
    }

    private void cleanTestData() {
        jdbcTemplate.update("DELETE FROM sale");
        jdbcTemplate.update("DELETE FROM product WHERE item_id LIKE 'SALE-TEST-%'");
    }
}
