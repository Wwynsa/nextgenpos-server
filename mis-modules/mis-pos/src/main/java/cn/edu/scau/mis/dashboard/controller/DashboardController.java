package cn.edu.scau.mis.dashboard.controller;

import cn.edu.scau.mis.common.Result;
import cn.edu.scau.mis.dashboard.service.DashboardService;
import cn.edu.scau.mis.dashboard.vo.CategoryQuantityVO;
import cn.edu.scau.mis.dashboard.vo.CategorySalesVO;
import cn.edu.scau.mis.dashboard.vo.MonthlySalesVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Tag(name = "数据仪表盘")
@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @Operation(summary = "商品类别销售额汇总")
    @GetMapping("/category-sales")
    public Result<List<CategorySalesVO>> categorySales(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        return Result.success(dashboardService.categorySales(startDate, endDate));
    }

    @Operation(summary = "年度订单月度销售额汇总")
    @GetMapping("/yearly-sales")
    public Result<List<MonthlySalesVO>> yearlySales(
            @RequestParam(required = false) Integer year
    ) {
        return Result.success(dashboardService.yearlySales(year));
    }

    @Operation(summary = "月度商品类别销量")
    @GetMapping("/monthly-category-quantity")
    public Result<List<CategoryQuantityVO>> monthlyCategoryQuantity(
            @RequestParam(required = false) String month
    ) {
        return Result.success(dashboardService.monthlyCategoryQuantity(month));
    }
}
