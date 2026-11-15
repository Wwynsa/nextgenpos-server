package cn.edu.scau.mis.dashboard;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.dashboard.service.DashboardService;
import cn.edu.scau.mis.dashboard.vo.CategoryQuantityVO;
import cn.edu.scau.mis.dashboard.vo.CategorySalesVO;
import cn.edu.scau.mis.dashboard.vo.MonthlySalesVO;
import cn.edu.scau.mis.mapper.DashboardMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private DashboardMapper dashboardMapper;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void categorySalesShouldConvertInclusiveDatesToHalfOpenTimeRange() {
        when(dashboardMapper.sumSalesAmountByCategory(any(), any()))
                .thenReturn(List.of(new CategorySalesVO(1L, "饮料", new BigDecimal("20.00"))));

        var result = dashboardService.categorySales(
                LocalDate.of(2025, 1, 1),
                LocalDate.of(2025, 1, 31)
        );

        assertEquals(1, result.size());
        assertEquals(new BigDecimal("20.00"), result.get(0).getSalesAmount());
        ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(dashboardMapper).sumSalesAmountByCategory(captor.capture(), captor.capture());
        assertEquals(LocalDateTime.of(2025, 1, 1, 0, 0), captor.getAllValues().get(0));
        assertEquals(LocalDateTime.of(2025, 2, 1, 0, 0), captor.getAllValues().get(1));
    }

    @Test
    void yearlySalesShouldFillMissingMonthsWithZero() {
        when(dashboardMapper.sumSalesAmountByMonth(2025)).thenReturn(List.of(
                new MonthlySalesVO(1, new BigDecimal("20.00")),
                new MonthlySalesVO(3, new BigDecimal("12.50"))
        ));

        List<MonthlySalesVO> result = dashboardService.yearlySales(2025);

        assertEquals(12, result.size());
        assertEquals(new BigDecimal("20.00"), result.get(0).getSalesAmount());
        assertEquals(BigDecimal.ZERO, result.get(1).getSalesAmount());
        assertEquals(new BigDecimal("12.50"), result.get(2).getSalesAmount());
    }

    @Test
    void monthlyCategoryQuantityShouldUseExclusiveNextMonthBoundary() {
        when(dashboardMapper.sumQuantityByCategory(any(), any()))
                .thenReturn(List.of(new CategoryQuantityVO(1L, "饮料", 3L)));

        var result = dashboardService.monthlyCategoryQuantity("2025-02");

        assertEquals(3L, result.get(0).getQuantity());
        verify(dashboardMapper).sumQuantityByCategory(
                eq(LocalDateTime.of(2025, 2, 1, 0, 0)),
                eq(LocalDateTime.of(2025, 3, 1, 0, 0))
        );
    }

    @Test
    void invalidDateRangeAndMonthShouldBeRejected() {
        assertThrows(BusinessException.class, () -> dashboardService.categorySales(
                LocalDate.of(2025, 2, 1),
                LocalDate.of(2025, 1, 1)
        ));
        assertThrows(BusinessException.class,
                () -> dashboardService.monthlyCategoryQuantity("2025-13"));
    }
}
