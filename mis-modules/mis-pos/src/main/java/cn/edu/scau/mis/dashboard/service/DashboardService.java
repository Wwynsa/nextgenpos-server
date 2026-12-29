package cn.edu.scau.mis.dashboard.service;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.dashboard.vo.CategoryQuantityVO;
import cn.edu.scau.mis.dashboard.vo.CategorySalesVO;
import cn.edu.scau.mis.dashboard.vo.MonthlySalesVO;
import cn.edu.scau.mis.mapper.DashboardMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final DashboardMapper dashboardMapper;

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "dashboardCategorySales")
    public List<CategorySalesVO> categorySales(LocalDate startDate, LocalDate endDate) {
        DateRange range = normalizeRange(startDate, endDate);
        return dashboardMapper.sumSalesAmountByCategory(range.startTime(), range.endTime());
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "dashboardYearlySales")
    public List<MonthlySalesVO> yearlySales(Integer year) {
        int targetYear = year == null ? LocalDate.now().getYear() : year;
        if (targetYear < 2000 || targetYear > LocalDate.now().getYear() + 1) {
            throw new BusinessException(400, "统计年度不合法");
        }

        List<MonthlySalesVO> rows = dashboardMapper.sumSalesAmountByMonth(targetYear);
        List<MonthlySalesVO> result = new ArrayList<>(12);
        for (int month = 1; month <= 12; month++) {
            int expectedMonth = month;
            BigDecimal amount = rows.stream()
                    .filter(row -> row.getMonth() != null && row.getMonth() == expectedMonth)
                    .map(MonthlySalesVO::getSalesAmount)
                    .findFirst()
                    .orElse(BigDecimal.ZERO);
            result.add(new MonthlySalesVO(month, amount));
        }
        return result;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "dashboardMonthlyQuantity")
    public List<CategoryQuantityVO> monthlyCategoryQuantity(String month) {
        YearMonth targetMonth;
        try {
            targetMonth = month == null || month.isBlank()
                    ? YearMonth.now()
                    : YearMonth.parse(month);
        } catch (DateTimeParseException exception) {
            throw new BusinessException(400, "统计月份格式应为 yyyy-MM");
        }
        return dashboardMapper.sumQuantityByCategory(
                targetMonth.atDay(1).atStartOfDay(),
                targetMonth.plusMonths(1).atDay(1).atStartOfDay()
        );
    }

    private DateRange normalizeRange(LocalDate startDate, LocalDate endDate) {
        LocalDate today = LocalDate.now();
        LocalDate start = startDate == null ? today.withDayOfMonth(1) : startDate;
        LocalDate end = endDate == null ? today : endDate;
        if (start.isAfter(end)) {
            throw new BusinessException(400, "开始日期不能晚于结束日期");
        }
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endTime = end.plusDays(1).atStartOfDay();
        return new DateRange(startTime, endTime);
    }

    private record DateRange(LocalDateTime startTime, LocalDateTime endTime) {
    }
}
