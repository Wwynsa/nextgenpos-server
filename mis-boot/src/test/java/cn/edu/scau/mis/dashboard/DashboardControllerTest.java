package cn.edu.scau.mis.dashboard;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.common.GlobalExceptionHandler;
import cn.edu.scau.mis.dashboard.controller.DashboardController;
import cn.edu.scau.mis.dashboard.service.DashboardService;
import cn.edu.scau.mis.dashboard.vo.CategoryQuantityVO;
import cn.edu.scau.mis.dashboard.vo.CategorySalesVO;
import cn.edu.scau.mis.dashboard.vo.MonthlySalesVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private DashboardService dashboardService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new DashboardController(dashboardService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void shouldReturnCategorySales() throws Exception {
        when(dashboardService.categorySales(
                eq(LocalDate.of(2025, 1, 1)),
                eq(LocalDate.of(2025, 1, 31))
        )).thenReturn(List.of(
                new CategorySalesVO(1L, "饮料", new BigDecimal("20.00"))
        ));

        mockMvc.perform(get("/api/dashboard/category-sales")
                        .param("startDate", "2025-01-01")
                        .param("endDate", "2025-01-31"))
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].categoryName").value("饮料"))
                .andExpect(jsonPath("$.data[0].salesAmount").value(20.00));
    }

    @Test
    void shouldReturnMonthlySalesAndCategoryQuantity() throws Exception {
        when(dashboardService.yearlySales(2025)).thenReturn(List.of(
                new MonthlySalesVO(1, new BigDecimal("20.00"))
        ));
        when(dashboardService.monthlyCategoryQuantity("2025-02")).thenReturn(List.of(
                new CategoryQuantityVO(1L, "饮料", 3L)
        ));

        mockMvc.perform(get("/api/dashboard/yearly-sales").param("year", "2025"))
                .andExpect(jsonPath("$.data[0].month").value(1))
                .andExpect(jsonPath("$.data[0].salesAmount").value(20.00));

        mockMvc.perform(get("/api/dashboard/monthly-category-quantity")
                        .param("month", "2025-02"))
                .andExpect(jsonPath("$.data[0].quantity").value(3));
    }

    @Test
    void shouldReturnBusinessErrorForInvalidFilter() throws Exception {
        when(dashboardService.categorySales(any(), any()))
                .thenThrow(new BusinessException(400, "开始日期不能晚于结束日期"));

        mockMvc.perform(get("/api/dashboard/category-sales")
                        .param("startDate", "2025-02-01")
                        .param("endDate", "2025-01-01"))
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("开始日期不能晚于结束日期"));
    }
}
