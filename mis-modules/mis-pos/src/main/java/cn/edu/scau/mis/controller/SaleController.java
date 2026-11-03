package cn.edu.scau.mis.controller;

import cn.edu.scau.mis.common.Result;
import cn.edu.scau.mis.dto.CreateSaleDTO;
import cn.edu.scau.mis.dto.SaleVO;
import cn.edu.scau.mis.service.SaleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "销售收银")
@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
public class SaleController {

    private final SaleService saleService;

    @Operation(summary = "创建销售并完成现金支付")
    @PostMapping
    public Result<SaleVO> create(@Valid @RequestBody CreateSaleDTO dto) {
        return Result.success("收银成功", saleService.createSale(dto));
    }

    @Operation(summary = "查询销售单详情")
    @GetMapping("/{id}")
    public Result<SaleVO> get(@PathVariable Long id) {
        return Result.success(saleService.getById(id));
    }
}
