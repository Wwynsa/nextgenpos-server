package cn.edu.scau.mis.salereturn;

import cn.edu.scau.mis.common.GlobalExceptionHandler;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.sale.domain.sale.SaleStatus;
import cn.edu.scau.mis.salereturn.application.command.CreateSaleReturnCommand;
import cn.edu.scau.mis.salereturn.application.result.ReturnableSaleDetail;
import cn.edu.scau.mis.salereturn.application.result.SaleReturnDetail;
import cn.edu.scau.mis.salereturn.application.service.SaleReturnAppService;
import cn.edu.scau.mis.salereturn.domain.ReturnableSaleSummary;
import cn.edu.scau.mis.salereturn.domain.SaleRefund;
import cn.edu.scau.mis.salereturn.domain.SaleReturn;
import cn.edu.scau.mis.salereturn.domain.SaleReturnItem;
import cn.edu.scau.mis.salereturn.interfaces.assembler.SaleReturnWebAssembler;
import cn.edu.scau.mis.salereturn.interfaces.controller.SaleReturnController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@ExtendWith(MockitoExtension.class)
class SaleReturnControllerTest {

    @Mock
    private SaleReturnAppService service;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new SaleReturnController(
                        service,
                        new SaleReturnWebAssembler()
                ))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnPaidSalesAndReturnableDetails() throws Exception {
        when(service.findPaidSales(null, 1, 10)).thenReturn(
                new PageResult<>(
                        List.of(new ReturnableSaleSummary(
                                8L,
                                "S-8",
                                Money.yuan(new BigDecimal("24.68")),
                                LocalDateTime.now(),
                                2
                        )),
                        1,
                        1,
                        10
                )
        );

        SaleItem item = SaleItem.restore(
                9L,
                1L,
                "测试商品",
                Money.yuan(new BigDecimal("12.34")),
                2,
                0,
                Money.yuan(new BigDecimal("24.68"))
        );
        Sale sale = Sale.restore(
                8L,
                "S-8",
                List.of(item),
                Money.yuan(new BigDecimal("24.68")),
                SaleStatus.PAID,
                LocalDateTime.now()
        );
        when(service.getReturnableSale(8L)).thenReturn(
                new ReturnableSaleDetail(sale, Map.of(9L, 0))
        );

        mockMvc.perform(get("/api/returns/paid-sales"))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].returnableQuantity").value(2));

        mockMvc.perform(get("/api/returns/sales/8/returnable"))
                .andExpect(jsonPath("$.data.saleNo").value("S-8"))
                .andExpect(jsonPath("$.data.items[0].returnableQuantity").value(2));
    }

    @Test
    void shouldCreateReturnAndExposeRefundResult() throws Exception {
        SaleItem original = SaleItem.restore(
                9L,
                1L,
                "测试商品",
                Money.yuan(new BigDecimal("12.34")),
                2,
                0,
                Money.yuan(new BigDecimal("24.68"))
        );
        Sale sale = Sale.restore(
                8L,
                "S-8",
                List.of(original),
                Money.yuan(new BigDecimal("24.68")),
                SaleStatus.PAID,
                LocalDateTime.now()
        );
        SaleReturnItem returnItem = SaleReturnItem.fromSaleItem(original, 1);
        SaleReturn saleReturn = SaleReturn.create(
                "R-1",
                8L,
                List.of(returnItem),
                "顾客退货",
                LocalDateTime.now()
        );
        saleReturn.assignPersistenceId(3L);
        SaleRefund refund = SaleRefund.cash(
                3L,
                8L,
                saleReturn.getRefundAmount(),
                LocalDateTime.now()
        );
        when(service.createReturn(any(CreateSaleReturnCommand.class)))
                .thenReturn(new SaleReturnDetail(sale, saleReturn, refund));

        mockMvc.perform(post("/api/returns")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "saleId": 8,
                                  "reason": "顾客退货",
                                  "items": [{"saleItemId": 9, "quantity": 1}]
                                }
                                """))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.refundAmount").value(12.34))
                .andExpect(jsonPath("$.data.refundMethod").value("CASH"));
    }
}
