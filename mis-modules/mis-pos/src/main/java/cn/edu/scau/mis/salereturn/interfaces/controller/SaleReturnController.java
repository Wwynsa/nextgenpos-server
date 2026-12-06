package cn.edu.scau.mis.salereturn.interfaces.controller;

import cn.edu.scau.mis.common.Result;
import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.salereturn.application.command.CreateSaleReturnCommand;
import cn.edu.scau.mis.salereturn.application.command.ReturnRequestLine;
import cn.edu.scau.mis.salereturn.application.service.SaleReturnAppService;
import cn.edu.scau.mis.salereturn.domain.ReturnableSaleSummary;
import cn.edu.scau.mis.salereturn.interfaces.assembler.SaleReturnWebAssembler;
import cn.edu.scau.mis.salereturn.interfaces.dto.request.CreateSaleReturnRequest;
import cn.edu.scau.mis.salereturn.interfaces.dto.response.ReturnPageResponse;
import cn.edu.scau.mis.salereturn.interfaces.dto.response.ReturnableSaleResponse;
import cn.edu.scau.mis.salereturn.interfaces.dto.response.ReturnableSaleSummaryResponse;
import cn.edu.scau.mis.salereturn.interfaces.dto.response.SaleReturnResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "退货管理")
@RestController
@RequestMapping("/api/returns")
@RequiredArgsConstructor
public class SaleReturnController {

    private final SaleReturnAppService saleReturnAppService;
    private final SaleReturnWebAssembler assembler;

    @Operation(summary = "查询仍有可退商品的已支付订单")
    @GetMapping("/paid-sales")
    public Result<ReturnPageResponse<ReturnableSaleSummaryResponse>> paidSales(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize
    ) {
        PageResult<ReturnableSaleSummary> page = saleReturnAppService.findPaidSales(
                keyword,
                pageNum,
                pageSize
        );
        return Result.success(assembler.toPageResponse(page));
    }

    @Operation(summary = "查询销售单可退明细")
    @GetMapping("/sales/{saleId}/returnable")
    public Result<ReturnableSaleResponse> returnableSale(@PathVariable Long saleId) {
        return Result.success(assembler.toReturnableResponse(
                saleReturnAppService.getReturnableSale(saleId)
        ));
    }

    @Operation(summary = "办理退货并生成退款记录")
    @PostMapping
    public Result<SaleReturnResponse> createReturn(
            @Valid @RequestBody CreateSaleReturnRequest request
    ) {
        CreateSaleReturnCommand command = new CreateSaleReturnCommand(
                request.saleId(),
                request.reason(),
                request.items().stream()
                        .map(item -> new ReturnRequestLine(
                                item.saleItemId(),
                                item.quantity()
                        ))
                        .toList()
        );
        return Result.success(
                "退货成功",
                assembler.toResponse(saleReturnAppService.createReturn(command))
        );
    }
}
