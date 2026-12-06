package cn.edu.scau.mis.salereturn;

import cn.edu.scau.mis.entity.Product;
import cn.edu.scau.mis.mapper.ProductMapper;
import cn.edu.scau.mis.sale.application.result.SaleDetail;
import cn.edu.scau.mis.sale.application.service.SaleAppService;
import cn.edu.scau.mis.salereturn.application.command.CreateSaleReturnCommand;
import cn.edu.scau.mis.salereturn.application.command.ReturnRequestLine;
import cn.edu.scau.mis.salereturn.application.result.SaleReturnDetail;
import cn.edu.scau.mis.salereturn.application.service.SaleReturnAppService;
import cn.edu.scau.mis.salereturn.domain.exception.ReturnDomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@Rollback
class SaleReturnIntegrationTest {

    @Autowired
    private SaleAppService saleAppService;
    @Autowired
    private SaleReturnAppService saleReturnAppService;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Product product;

    @BeforeEach
    void setUp() {
        jdbcTemplate.update("DELETE FROM sale");
        jdbcTemplate.update("DELETE FROM product WHERE item_id LIKE 'RETURN-TEST-%'");
        product = createProduct(100);
    }

    @Test
    void shouldReturnPartiallyAndCreateRefundAndRestoreStock() {
        SaleDetail paid = createPaidSale(3);
        Long saleItemId = paid.sale().getItems().get(0).getId();

        SaleReturnDetail result = returnItems(paid.sale().getId(), saleItemId, 1);

        assertEquals(0, new BigDecimal("12.34").compareTo(
                result.saleReturn().getRefundAmount().getAmount()
        ));
        assertEquals("CASH", result.refund().getMethod());
        assertEquals(98, productMapper.selectById(product.getId()).getStock());
        assertEquals(1, count("sale_return"));
        assertEquals(1, count("sale_return_item"));
        assertEquals(1, count("sale_refund"));
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT returned_quantity FROM sale_item WHERE id=?",
                Integer.class,
                saleItemId
        ));
    }

    @Test
    void shouldAllowMultipleReturnsUntilQuantityIsExhausted() {
        SaleDetail paid = createPaidSale(2);
        Long saleItemId = paid.sale().getItems().get(0).getId();

        returnItems(paid.sale().getId(), saleItemId, 1);
        returnItems(paid.sale().getId(), saleItemId, 1);

        assertThrows(ReturnDomainException.class,
                () -> returnItems(paid.sale().getId(), saleItemId, 1));

        assertEquals(100, productMapper.selectById(product.getId()).getStock());
        assertEquals(2, count("sale_return"));
        assertEquals(2, count("sale_refund"));
        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT returned_quantity FROM sale_item WHERE id=?",
                Integer.class,
                saleItemId
        ));
    }

    @Test
    void shouldRollbackAllReturnDataWhenQuantityExceedsOriginalSale() {
        SaleDetail paid = createPaidSale(1);
        Long saleItemId = paid.sale().getItems().get(0).getId();

        assertThrows(ReturnDomainException.class,
                () -> returnItems(paid.sale().getId(), saleItemId, 2));

        assertEquals(99, productMapper.selectById(product.getId()).getStock());
        assertEquals(0, count("sale_return"));
        assertEquals(0, count("sale_return_item"));
        assertEquals(0, count("sale_refund"));
        assertEquals(0, jdbcTemplate.queryForObject(
                "SELECT returned_quantity FROM sale_item WHERE id=?",
                Integer.class,
                saleItemId
        ));
    }

    @Test
    void shouldListOnlyPaidSalesWithReturnableItems() {
        SaleDetail paid = createPaidSale(1);
        Long saleItemId = paid.sale().getItems().get(0).getId();
        assertEquals(1, saleReturnAppService.findPaidSales(null, 1, 10).total());
        returnItems(paid.sale().getId(), saleItemId, 1);

        var page = saleReturnAppService.findPaidSales(null, 1, 10);

        assertEquals(0, page.total());
    }

    private SaleDetail createPaidSale(int quantity) {
        SaleDetail created = saleAppService.makeNewSale();
        Long saleId = created.sale().getId();
        saleAppService.enterItem(saleId, product.getId(), quantity);
        saleAppService.endSale(saleId);
        return saleAppService.makePayment(saleId, new BigDecimal("100.00"));
    }

    private SaleReturnDetail returnItems(Long saleId, Long saleItemId, int quantity) {
        return saleReturnAppService.createReturn(new CreateSaleReturnCommand(
                saleId,
                "顾客退货",
                List.of(new ReturnRequestLine(saleItemId, quantity))
        ));
    }

    private Product createProduct(int stock) {
        Product item = new Product();
        item.setCategoryId(1L);
        item.setItemId("RETURN-TEST-1");
        item.setName("退货测试商品");
        item.setDescription("退货集成测试");
        item.setPrice(new BigDecimal("12.34"));
        item.setStock(stock);
        item.setUnit("件");
        item.setStatus(1);
        productMapper.insert(item);
        return item;
    }

    private int count(String table) {
        Integer value = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM " + table,
                Integer.class
        );
        return value == null ? 0 : value;
    }
}
