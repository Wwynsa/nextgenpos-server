package cn.edu.scau.mis.sale;

import cn.edu.scau.mis.entity.Product;
import cn.edu.scau.mis.mapper.ProductMapper;
import cn.edu.scau.mis.sale.application.result.SaleDetail;
import cn.edu.scau.mis.sale.application.result.PaymentFlowDetail;
import cn.edu.scau.mis.sale.application.service.SaleAppService;
import cn.edu.scau.mis.sale.domain.event.SalePaidEvent;
import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.sale.SaleStatus;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import cn.edu.scau.mis.sale.domain.pricing.BestPriceCompositeStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.RecordApplicationEvents;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
@RecordApplicationEvents
class SaleAppServiceIntegrationTest {

    @Autowired
    private SaleAppService saleAppService;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private org.springframework.test.context.event.ApplicationEvents applicationEvents;

    private Product productA;
    private Product productB;
    private Product lowStock;

    @BeforeEach
    void setUp() {
        cleanTestData();
        productA = createProduct("DDD-TEST-A", "DDD测试饮料A", "12.34", 10);
        productB = createProduct("DDD-TEST-B", "DDD测试零食B", "2.10", 5);
        lowStock = createProduct("DDD-TEST-LOW", "DDD测试仅一件", "9.99", 1);
    }

    @AfterEach
    void tearDown() {
        cleanTestData();
    }

    @Test
    void shouldCompleteFourEventCheckoutAndPublishEvent() {
        SaleDetail created = saleAppService.makeNewSale();
        Long saleId = created.sale().getId();
        assertEquals(SaleStatus.PENDING, created.sale().getStatus());

        saleAppService.enterItem(saleId, productA.getId(), 2);
        SaleDetail afterSecondItem = saleAppService.enterItem(saleId, productB.getId(), 3);
        assertEquals(new BigDecimal("30.98"), afterSecondItem.sale().calculateTotal().getAmount());

        SaleDetail ended = saleAppService.endSale(saleId);
        assertEquals(SaleStatus.ENDED, ended.sale().getStatus());
        assertEquals(new BigDecimal("30.98"), ended.sale().getTotal().getAmount());

        SaleDetail paid = saleAppService.makePayment(saleId, new BigDecimal("50.00"));
        assertEquals(SaleStatus.PAID, paid.sale().getStatus());
        assertEquals(new BigDecimal("19.02"), paid.payment().getChange().getAmount());
        assertEquals(8, productMapper.selectById(productA.getId()).getStock());
        assertEquals(2, productMapper.selectById(productB.getId()).getStock());
        assertEquals(1, count("sale"));
        assertEquals(2, count("sale_item"));
        assertEquals(1, count("payment"));
        assertEquals(1, applicationEvents.stream(SalePaidEvent.class).count());
    }

    @Test
    void shouldHangEndedSaleAndResumeWithSamePaymentMethod() {
        Long heldSaleId = saleAppService.makeNewSale().sale().getId();
        saleAppService.enterItem(heldSaleId, productA.getId(), 1);
        saleAppService.endSale(heldSaleId);

        Long normalSaleId = saleAppService.makeNewSale().sale().getId();
        saleAppService.enterItem(normalSaleId, productB.getId(), 1);
        saleAppService.endSale(normalSaleId);
        saleAppService.makePayment(normalSaleId, new BigDecimal("10.00"));

        PageResult<Sale> page = saleAppService.findUnpaid(null, null, 1, 10);
        assertEquals(1, page.total());
        assertEquals(heldSaleId, page.records().get(0).getId());
        assertEquals(10, productMapper.selectById(productA.getId()).getStock());

        SaleDetail resumed = saleAppService.getById(heldSaleId);
        assertEquals(SaleStatus.ENDED, resumed.sale().getStatus());
        saleAppService.makePayment(heldSaleId, new BigDecimal("20.00"));

        assertEquals(9, productMapper.selectById(productA.getId()).getStock());
        assertEquals(0, saleAppService.findUnpaid(null, null, 1, 10).total());
    }

    @Test
    void shouldRollbackStatusWhenStockIsInsufficient() {
        Long saleId = saleAppService.makeNewSale().sale().getId();
        saleAppService.enterItem(saleId, productA.getId(), 2);
        saleAppService.enterItem(saleId, lowStock.getId(), 2);
        saleAppService.endSale(saleId);

        SaleDomainException error = assertThrows(SaleDomainException.class,
                () -> saleAppService.makePayment(saleId, new BigDecimal("100.00")));

        assertTrue(error.getMessage().contains("库存不足"));
        assertEquals("ENDED", jdbcTemplate.queryForObject(
                "SELECT status FROM sale WHERE id = ?", String.class, saleId));
        assertEquals(10, productMapper.selectById(productA.getId()).getStock());
        assertEquals(1, productMapper.selectById(lowStock.getId()).getStock());
        assertEquals(0, count("payment"));
    }

    @Test
    void shouldRejectSecondPaymentWithoutSecondPaymentRecordOrStockDeduction() {
        Long saleId = saleAppService.makeNewSale().sale().getId();
        saleAppService.enterItem(saleId, productA.getId(), 1);
        saleAppService.endSale(saleId);
        saleAppService.makePayment(saleId, new BigDecimal("20.00"));

        assertThrows(SaleDomainException.class,
                () -> saleAppService.makePayment(saleId, new BigDecimal("20.00")));

        assertEquals(9, productMapper.selectById(productA.getId()).getStock());
        assertEquals(1, count("payment"));
    }

    @Test
    void shouldAllowOnlyOneConcurrentPayment() throws Exception {
        Long saleId = saleAppService.makeNewSale().sale().getId();
        saleAppService.enterItem(saleId, productA.getId(), 1);
        saleAppService.endSale(saleId);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<Boolean>> futures = List.of(
                    executor.submit(() -> attemptConcurrentPayment(saleId, ready, start)),
                    executor.submit(() -> attemptConcurrentPayment(saleId, ready, start))
            );
            ready.await();
            start.countDown();

            long successCount = 0;
            for (Future<Boolean> future : futures) {
                if (future.get()) {
                    successCount++;
                }
            }
            assertEquals(1, successCount);
        } finally {
            executor.shutdownNow();
        }

        assertEquals(9, productMapper.selectById(productA.getId()).getStock());
        assertEquals(1, count("payment"));
        assertEquals("PAID", jdbcTemplate.queryForObject(
                "SELECT status FROM sale WHERE id = ?", String.class, saleId));
    }

    @Test
    void shouldFilterUnpaidSalesByStatusAndKeyword() {
        Long pendingId = saleAppService.makeNewSale().sale().getId();
        saleAppService.enterItem(pendingId, productA.getId(), 1);

        Long endedId = saleAppService.makeNewSale().sale().getId();
        saleAppService.enterItem(endedId, productB.getId(), 1);
        saleAppService.endSale(endedId);

        assertEquals(1, saleAppService.findUnpaid(SaleStatus.PENDING, null, 1, 10).total());
        assertEquals(1, saleAppService.findUnpaid(SaleStatus.ENDED, null, 1, 10).total());
        PageResult<Sale> keywordPage =
                saleAppService.findUnpaid(null, "零食", 1, 10);
        assertEquals(1, keywordPage.total());
        assertEquals(endedId, keywordPage.records().get(0).getId());
    }

    @Test
    void shouldCompleteAlipaySandboxMockInTwoPhasesAndPersistTradeNo() {
        Long saleId = saleAppService.makeNewSale().sale().getId();
        saleAppService.enterItem(saleId, productA.getId(), 1);
        saleAppService.endSale(saleId);

        PaymentFlowDetail started = saleAppService.startMobilePayment(saleId, PaymentMethod.ALIPAY);
        assertEquals("PENDING", started.attempt().status().name());
        assertTrue(started.attempt().paymentUrl().contains("cashier"));
        assertEquals("ENDED", jdbcTemplate.queryForObject(
                "SELECT status FROM sale WHERE id = ?", String.class, saleId));
        assertEquals(0, count("payment"));

        SaleDetail paid = saleAppService.confirmMobilePayment(saleId, PaymentMethod.ALIPAY);

        assertEquals(SaleStatus.PAID, paid.sale().getStatus());
        assertEquals(PaymentMethod.ALIPAY, paid.payment().getMethod());
        assertTrue(paid.payment().getChannelTradeNo() != null
                && !paid.payment().getChannelTradeNo().isBlank());
        assertEquals(1, count("payment"));
        assertEquals(9, productMapper.selectById(productA.getId()).getStock());
    }

    @Test
    void shouldCompleteWechatMockAndPersistTransactionId() {
        Long saleId = saleAppService.makeNewSale().sale().getId();
        saleAppService.enterItem(saleId, productB.getId(), 1);
        saleAppService.endSale(saleId);

        saleAppService.startMobilePayment(saleId, PaymentMethod.WECHAT);
        SaleDetail paid = saleAppService.confirmMobilePayment(saleId, PaymentMethod.WECHAT);

        assertEquals(PaymentMethod.WECHAT, paid.payment().getMethod());
        assertEquals(1, count("payment"));
        assertEquals(4, productMapper.selectById(productB.getId()).getStock());
    }

    @Test
    void shouldApplyBestPriceCompositeAndPersistPricingSnapshot() {
        Long saleId = saleAppService.makeNewSale().sale().getId();
        saleAppService.enterItem(saleId, productA.getId(), 10);
        saleAppService.endSale(saleId);

        var options = saleAppService.getPricingOptions(saleId);
        assertEquals(4, options.size());
        assertEquals(BestPriceCompositeStrategy.CODE, options.get(3).strategyCode());
        assertEquals(new BigDecimal("103.40"), options.get(3).finalAmount().getAmount());

        SaleDetail paid = saleAppService.makePayment(
                saleId,
                PaymentMethod.CASH,
                new BigDecimal("200.00"),
                BestPriceCompositeStrategy.CODE
        );

        assertEquals(new BigDecimal("123.40"), paid.sale().getOriginalTotal().getAmount());
        assertEquals(new BigDecimal("20.00"), paid.sale().getPricing().discountAmount().getAmount());
        assertEquals(new BigDecimal("103.40"), paid.sale().getTotal().getAmount());
        assertEquals(BestPriceCompositeStrategy.CODE, paid.sale().getPricing().strategyCode());
        assertEquals(new BigDecimal("96.60"), paid.payment().getChange().getAmount());
        assertEquals(new BigDecimal("103.40"), jdbcTemplate.queryForObject(
                "SELECT final_amount FROM sale WHERE id = ?",
                BigDecimal.class,
                saleId
        ));
    }

    private Product createProduct(String itemId, String name, String price, int stock) {
        Product product = new Product();
        product.setCategoryId(1L);
        product.setItemId(itemId);
        product.setName(name);
        product.setDescription("DDD 销售测试商品");
        product.setPrice(new BigDecimal(price));
        product.setStock(stock);
        product.setUnit("件");
        product.setStatus(1);
        productMapper.insert(product);
        return product;
    }

    private boolean attemptConcurrentPayment(
            Long saleId,
            CountDownLatch ready,
            CountDownLatch start
    ) throws InterruptedException {
        ready.countDown();
        start.await();
        try {
            saleAppService.makePayment(saleId, new BigDecimal("20.00"));
            return true;
        } catch (SaleDomainException exception) {
            return false;
        }
    }

    private int count(String table) {
        Integer value = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return value == null ? 0 : value;
    }

    private void cleanTestData() {
        jdbcTemplate.update("DELETE FROM sale");
        jdbcTemplate.update("DELETE FROM product WHERE item_id LIKE 'DDD-TEST-%'");
    }
}
