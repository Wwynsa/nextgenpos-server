package cn.edu.scau.mis;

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
import java.util.List;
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
    private Product lowStockProduct;

    @BeforeEach
    void setUp() {
        cleanTestData();
        productA = createProduct("SALE-TEST-API-A", "接口测试饮料A", "12.34", 10);
        productB = createProduct("SALE-TEST-API-B", "接口测试零食B", "2.10", 5);
        lowStockProduct = createProduct("SALE-TEST-API-LOW", "接口测试仅一件", "9.99", 1);
    }

    @AfterEach
    void tearDown() {
        cleanTestData();
    }

    @Test
    void shouldCreateCashSaleThroughApiAndQueryDetails() throws Exception {
        String body = requestJson(List.of(
                Map.of("productId", productA.getId(), "quantity", 2),
                Map.of("productId", productB.getId(), "quantity", 3)
        ), "50.00");

        MvcResult createResult = mockMvc.perform(post("/api/sales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("收银成功"))
                .andExpect(jsonPath("$.data.status").value("PAID"))
                .andExpect(jsonPath("$.data.totalAmount").value(30.98))
                .andExpect(jsonPath("$.data.cashTendered").value(50.00))
                .andExpect(jsonPath("$.data.changeAmount").value(19.02))
                .andExpect(jsonPath("$.data.paymentMethod").value("CASH"))
                .andExpect(jsonPath("$.data.items.length()").value(2))
                .andReturn();

        JsonNode response = objectMapper.readTree(createResult.getResponse().getContentAsString());
        long saleId = response.path("data").path("saleId").asLong();
        String saleNo = response.path("data").path("saleNo").asText();

        mockMvc.perform(get("/api/sales/{id}", saleId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.saleId").value(saleId))
                .andExpect(jsonPath("$.data.saleNo").value(saleNo))
                .andExpect(jsonPath("$.data.items[0].productName").value("接口测试饮料A"))
                .andExpect(jsonPath("$.data.items[1].subtotal").value(6.30));

        assertEquals(8, productMapper.selectById(productA.getId()).getStock());
        assertEquals(2, productMapper.selectById(productB.getId()).getStock());
    }

    @Test
    void shouldRollbackApiSaleWhenStockIsInsufficient() throws Exception {
        String body = requestJson(List.of(
                Map.of("productId", productA.getId(), "quantity", 2),
                Map.of("productId", lowStockProduct.getId(), "quantity", 2)
        ), "100.00");

        mockMvc.perform(post("/api/sales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(409))
                .andExpect(jsonPath("$.message").value("商品库存不足: 接口测试仅一件"));

        assertNoSaleData();
        assertEquals(10, productMapper.selectById(productA.getId()).getStock());
        assertEquals(1, productMapper.selectById(lowStockProduct.getId()).getStock());
    }

    @Test
    void shouldRejectInsufficientCashThroughApi() throws Exception {
        String body = requestJson(List.of(
                Map.of("productId", productA.getId(), "quantity", 1)
        ), "10.00");

        mockMvc.perform(post("/api/sales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("实收金额不足")));

        assertNoSaleData();
        assertEquals(10, productMapper.selectById(productA.getId()).getStock());
    }

    @Test
    void shouldRejectMissingProductThroughApi() throws Exception {
        String body = requestJson(List.of(
                Map.of("productId", 999_999_999L, "quantity", 1)
        ), "100.00");

        mockMvc.perform(post("/api/sales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("商品不存在: 999999999"));

        assertNoSaleData();
    }

    @Test
    void shouldRejectEmptyItemsThroughApi() throws Exception {
        String body = requestJson(List.of(), "100.00");

        mockMvc.perform(post("/api/sales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("购物清单不能为空"));

        assertNoSaleData();
    }

    @Test
    void shouldRejectNonPositiveQuantityThroughApi() throws Exception {
        String body = requestJson(List.of(
                Map.of("productId", productA.getId(), "quantity", 0)
        ), "100.00");

        mockMvc.perform(post("/api/sales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("购买数量必须为正整数"));

        assertNoSaleData();
        assertEquals(10, productMapper.selectById(productA.getId()).getStock());
    }

    @Test
    void shouldRejectFractionalQuantityWithClearMessage() throws Exception {
        String body = """
                {
                  "items": [{"productId": %d, "quantity": 1.5}],
                  "cashTendered": 100.00
                }
                """.formatted(productA.getId());

        mockMvc.perform(post("/api/sales")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value(
                        "请求体格式错误，请检查数量必须为整数、金额必须为数字"));

        assertNoSaleData();
        assertEquals(10, productMapper.selectById(productA.getId()).getStock());
    }

    @Test
    void shouldReturnNotFoundForMissingSale() throws Exception {
        mockMvc.perform(get("/api/sales/{id}", 999_999_999L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("销售单不存在: 999999999"));
    }

    private String requestJson(List<Map<String, Object>> items, String cashTendered) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
                "items", items,
                "cashTendered", new BigDecimal(cashTendered)
        ));
    }

    private Product createProduct(String itemId, String name, String price, int stock) {
        Product product = new Product();
        product.setCategoryId(1L);
        product.setItemId(itemId);
        product.setName(name);
        product.setDescription("接口销售测试商品");
        product.setPrice(new BigDecimal(price));
        product.setStock(stock);
        product.setUnit("件");
        product.setStatus(1);
        productMapper.insert(product);
        return product;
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
