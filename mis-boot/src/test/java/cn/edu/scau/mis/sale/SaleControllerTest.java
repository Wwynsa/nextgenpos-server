package cn.edu.scau.mis.sale;

import cn.edu.scau.mis.entity.Product;
import cn.edu.scau.mis.mapper.ProductMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SaleControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private ProductMapper productMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Product productA;
    private Product productB;
    private Product lowStock;

    @BeforeEach
    void setUp() {
        cleanTestData();
        productA = createProduct("DDD-API-A", "接口测试饮料A", "12.34", 10);
        productB = createProduct("DDD-API-B", "接口测试零食B", "2.10", 5);
        lowStock = createProduct("DDD-API-LOW", "接口测试仅一件", "9.99", 1);
    }

    @AfterEach
    void tearDown() {
        cleanTestData();
    }

    @Test
    void shouldCompleteFourEventsThroughApi() throws Exception {
        long saleId = createSale();

        mockMvc.perform(post("/api/sales/{id}/items", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(productA.getId(), 2)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.items[0].subtotal").value(24.68));

        mockMvc.perform(post("/api/sales/{id}/items", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(productB.getId(), 3)))
                .andExpect(jsonPath("$.data.items.length()").value(2));

        mockMvc.perform(post("/api/sales/{id}/end", saleId))
                .andExpect(jsonPath("$.data.status").value("ENDED"))
                .andExpect(jsonPath("$.data.totalAmount").value(30.98))
                .andExpect(jsonPath("$.data.canPay").value(true));

        mockMvc.perform(post("/api/sales/{id}/payment", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentJson("50.00")))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.payment.method").value("CASH"))
                .andExpect(jsonPath("$.data.payment.changeAmount").value(19.02));

        mockMvc.perform(get("/api/sales/{id}", saleId))
                .andExpect(jsonPath("$.data.payment.cashTendered").value(50.00))
                .andExpect(jsonPath("$.data.items[0].productName").value("接口测试饮料A"));

        assertEquals(8, productMapper.selectById(productA.getId()).getStock());
        assertEquals(2, productMapper.selectById(productB.getId()).getStock());
        assertEquals(1, count("payment"));
    }

    @Test
    void shouldHangAndResumeSaleThroughUnpaidList() throws Exception {
        long heldId = createSale();
        addItem(heldId, productA.getId(), 1);
        mockMvc.perform(post("/api/sales/{id}/end", heldId))
                .andExpect(jsonPath("$.data.status").value("ENDED"));

        long paidId = createSale();
        addItem(paidId, productB.getId(), 1);
        mockMvc.perform(post("/api/sales/{id}/end", paidId));
        mockMvc.perform(post("/api/sales/{id}/payment", paidId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentJson("10.00")))
                .andExpect(jsonPath("$.data.status").value("PAID"));

        mockMvc.perform(get("/api/sales/unpaid")
                        .param("status", "ENDED")
                        .param("keyword", "饮料"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].saleId").value(heldId))
                .andExpect(jsonPath("$.data.list[0].status").value("ENDED"));
        assertEquals(10, productMapper.selectById(productA.getId()).getStock());

        mockMvc.perform(get("/api/sales/{id}", heldId))
                .andExpect(jsonPath("$.data.status").value("ENDED"))
                .andExpect(jsonPath("$.data.payment").doesNotExist());

        mockMvc.perform(post("/api/sales/{id}/payment", heldId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentJson("20.00")))
                .andExpect(jsonPath("$.data.status").value("PAID"));
        assertEquals(9, productMapper.selectById(productA.getId()).getStock());
    }

    @Test
    void shouldRejectPaymentBeforeEndAndInsufficientCash() throws Exception {
        long pendingId = createSale();
        addItem(pendingId, productA.getId(), 1);

        mockMvc.perform(post("/api/sales/{id}/payment", pendingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentJson("20.00")))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("订单尚未结束，不能支付"));

        mockMvc.perform(post("/api/sales/{id}/end", pendingId));
        mockMvc.perform(post("/api/sales/{id}/payment", pendingId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentJson("10.00")))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("实收金额不足")
                ));

        assertEquals(10, productMapper.selectById(productA.getId()).getStock());
        assertEquals(0, count("payment"));
        assertEquals("ENDED", saleStatus(pendingId));
    }

    @Test
    void shouldRollbackStateAndStockWhenOneItemHasInsufficientStock() throws Exception {
        long saleId = createSale();
        addItem(saleId, productA.getId(), 2);
        addItem(saleId, lowStock.getId(), 2);
        mockMvc.perform(post("/api/sales/{id}/end", saleId));

        mockMvc.perform(post("/api/sales/{id}/payment", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentJson("100.00")))
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("商品库存不足")
                ));

        assertEquals(10, productMapper.selectById(productA.getId()).getStock());
        assertEquals(1, productMapper.selectById(lowStock.getId()).getStock());
        assertEquals("ENDED", saleStatus(saleId));
        assertEquals(0, count("payment"));
    }

    @Test
    void shouldRejectRepeatedPayment() throws Exception {
        long saleId = createSale();
        addItem(saleId, productA.getId(), 1);
        mockMvc.perform(post("/api/sales/{id}/end", saleId));
        mockMvc.perform(post("/api/sales/{id}/payment", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentJson("20.00")))
                .andExpect(jsonPath("$.data.status").value("PAID"));

        mockMvc.perform(post("/api/sales/{id}/payment", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(paymentJson("20.00")))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("订单已支付，不能重复支付"));

        assertEquals(9, productMapper.selectById(productA.getId()).getStock());
        assertEquals(1, count("payment"));
    }

    @Test
    void shouldRejectMissingProductAndInvalidQuantity() throws Exception {
        long saleId = createSale();

        mockMvc.perform(post("/api/sales/{id}/items", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(999_999_999L, 1)))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("商品不存在: 999999999"));

        mockMvc.perform(post("/api/sales/{id}/items", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(productA.getId(), 0)))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("购买数量必须为正整数"));

        assertEquals(0, count("sale_item"));
    }

    @Test
    void shouldCreateAndConfirmAlipayOrderThroughApi() throws Exception {
        long saleId = createSale();
        addItem(saleId, productA.getId(), 1);
        mockMvc.perform(post("/api/sales/{id}/end", saleId))
                .andExpect(jsonPath("$.data.status").value("ENDED"));

        mockMvc.perform(post("/api/sales/{id}/payment/mobile", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("method", "ALIPAY"))))
                .andExpect(jsonPath("$.data.method").value("ALIPAY"))
                .andExpect(jsonPath("$.data.state").value("PENDING"))
                .andExpect(jsonPath("$.data.paymentUrl").isNotEmpty());
        assertEquals("ENDED", saleStatus(saleId));
        assertEquals(0, count("payment"));

        mockMvc.perform(post("/api/sales/{id}/payment/mobile/confirm", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("method", "ALIPAY"))))
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.payment.method").value("ALIPAY"))
                .andExpect(jsonPath("$.data.payment.channelTradeNo").isNotEmpty());
        assertEquals("PAID", saleStatus(saleId));
        assertEquals(1, count("payment"));
    }

    @Test
    void shouldListPricingOptionsAndPersistBestPriceOnCashPayment() throws Exception {
        long saleId = createSale();
        addItem(saleId, productA.getId(), 10);
        mockMvc.perform(post("/api/sales/{id}/end", saleId));

        mockMvc.perform(get("/api/sales/{id}/pricing-options", saleId))
                .andExpect(jsonPath("$.data.length()").value(4))
                .andExpect(jsonPath("$.data[0].strategyCode").value("ORIGINAL"))
                .andExpect(jsonPath("$.data[1].strategyCode").value("FIXED_DISCOUNT"))
                .andExpect(jsonPath("$.data[2].strategyCode").value("FULL_REDUCTION"))
                .andExpect(jsonPath("$.data[3].strategyCode").value("BEST_PRICE"))
                .andExpect(jsonPath("$.data[3].finalAmount").value(103.40));

        mockMvc.perform(post("/api/sales/{id}/payment", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "method", "CASH",
                                "cashTendered", new BigDecimal("200.00"),
                                "pricingStrategyCode", "BEST_PRICE"
                        ))))
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.originalAmount").value(123.40))
                .andExpect(jsonPath("$.data.discountAmount").value(20.00))
                .andExpect(jsonPath("$.data.discountedAmount").value(103.40))
                .andExpect(jsonPath("$.data.finalPaymentAmount").value(103.40))
                .andExpect(jsonPath("$.data.pricingStrategyCode").value("BEST_PRICE"))
                .andExpect(jsonPath("$.data.payment.amount").value(103.40));
    }

    private long createSale() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/sales"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PENDING"))
                .andExpect(jsonPath("$.data.totalAmount").value(0.00))
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.path("data").path("saleId").asLong();
    }

    private void addItem(long saleId, Long productId, int quantity) throws Exception {
        mockMvc.perform(post("/api/sales/{id}/items", saleId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemJson(productId, quantity)))
                .andExpect(jsonPath("$.code").value(200));
    }

    private String itemJson(Long productId, int quantity) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "productId", productId,
                "quantity", quantity
        ));
    }

    private String paymentJson(String cashTendered) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "cashTendered", new BigDecimal(cashTendered)
        ));
    }

    private String saleStatus(long saleId) {
        return jdbcTemplate.queryForObject(
                "SELECT status FROM sale WHERE id = ?",
                String.class,
                saleId
        );
    }

    private Product createProduct(String itemId, String name, String price, int stock) {
        Product product = new Product();
        product.setCategoryId(1L);
        product.setItemId(itemId);
        product.setName(name);
        product.setDescription("DDD 接口测试商品");
        product.setPrice(new BigDecimal(price));
        product.setStock(stock);
        product.setUnit("件");
        product.setStatus(1);
        productMapper.insert(product);
        return product;
    }

    private int count(String table) {
        Integer value = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + table, Integer.class);
        return value == null ? 0 : value;
    }

    private void cleanTestData() {
        jdbcTemplate.update("DELETE FROM sale");
        jdbcTemplate.update("DELETE FROM product WHERE item_id LIKE 'DDD-API-%'");
    }
}
