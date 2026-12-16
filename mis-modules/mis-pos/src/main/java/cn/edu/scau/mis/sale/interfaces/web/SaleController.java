package cn.edu.scau.mis.sale.interfaces.web;

import cn.edu.scau.mis.common.Result;
import cn.edu.scau.mis.sale.application.result.SaleDetail;
import cn.edu.scau.mis.sale.application.result.PaymentFlowDetail;
import cn.edu.scau.mis.sale.application.service.SaleAppService;
import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.sale.SaleStatus;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import cn.edu.scau.mis.sale.interfaces.assembler.SaleWebAssembler;
import cn.edu.scau.mis.sale.interfaces.dto.request.EnterItemRequest;
import cn.edu.scau.mis.sale.interfaces.dto.request.MakePaymentRequest;
import cn.edu.scau.mis.sale.interfaces.dto.request.MobilePaymentRequest;
import cn.edu.scau.mis.sale.interfaces.dto.response.MobilePaymentResponse;
import cn.edu.scau.mis.sale.interfaces.dto.response.PricingOptionResponse;
import cn.edu.scau.mis.sale.interfaces.dto.response.SalePageResponse;
import cn.edu.scau.mis.sale.interfaces.dto.response.SaleResponse;
import cn.edu.scau.mis.sale.interfaces.dto.response.UnpaidSaleResponse;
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

import java.util.List;

@Tag(name = "销售收银")
@RestController
@RequestMapping("/api/sales")
@RequiredArgsConstructor
public class SaleController {

    private final SaleAppService saleAppService;
    private final SaleWebAssembler assembler;

    @Operation(summary = "makeNewSale：开始一张新销售单")
    @PostMapping
    public Result<SaleResponse> makeNewSale() {
        SaleDetail detail = saleAppService.makeNewSale();
        return Result.success("新销售单已创建", assembler.toResponse(detail));
    }

    @Operation(summary = "enterItem：向订单添加商品")
    @PostMapping("/{saleId}/items")
    public Result<SaleResponse> enterItem(
            @PathVariable Long saleId,
            @Valid @RequestBody EnterItemRequest request
    ) {
        SaleDetail detail = saleAppService.enterItem(
                saleId,
                request.productId(),
                request.quantity()
        );
        return Result.success("商品已加入订单", assembler.toResponse(detail));
    }

    @Operation(summary = "endSale：结束订单并定稿总金额")
    @PostMapping("/{saleId}/end")
    public Result<SaleResponse> endSale(@PathVariable Long saleId) {
        SaleDetail detail = saleAppService.endSale(saleId);
        return Result.success("订单已结束", assembler.toResponse(detail));
    }

    @Operation(summary = "makePayment：现金收款（兼容旧请求）")
    @PostMapping("/{saleId}/payment")
    public Result<SaleResponse> makePayment(
            @PathVariable Long saleId,
            @Valid @RequestBody MakePaymentRequest request
    ) {
        PaymentMethod method = request.method() == null ? PaymentMethod.CASH : request.method();
        SaleDetail detail = saleAppService.makePayment(
                saleId,
                method,
                request.cashTendered(),
                request.pricingStrategyCode()
        );
        return Result.success("收款成功", assembler.toResponse(detail));
    }

    @Operation(summary = "startMobilePayment：创建微信/支付宝支付订单")
    @PostMapping("/{saleId}/payment/mobile")
    public Result<MobilePaymentResponse> startMobilePayment(
            @PathVariable Long saleId,
            @Valid @RequestBody MobilePaymentRequest request
    ) {
        PaymentFlowDetail detail = saleAppService.startMobilePayment(
                saleId,
                request.method(),
                request.pricingStrategyCode()
        );
        return Result.success("支付订单已创建", assembler.toMobilePaymentResponse(detail));
    }

    @Operation(summary = "confirmMobilePayment：主动查询渠道并确认支付")
    @PostMapping("/{saleId}/payment/mobile/confirm")
    public Result<SaleResponse> confirmMobilePayment(
            @PathVariable Long saleId,
            @Valid @RequestBody MobilePaymentRequest request
    ) {
        SaleDetail detail = saleAppService.confirmMobilePayment(
                saleId,
                request.method(),
                request.pricingStrategyCode()
        );
        return Result.success("支付成功", assembler.toResponse(detail));
    }

    @Operation(summary = "查询当前订单可用的优惠策略及自动计算结果")
    @GetMapping("/{saleId}/pricing-options")
    public Result<List<PricingOptionResponse>> pricingOptions(@PathVariable Long saleId) {
        List<PricingOptionResponse> options = saleAppService.getPricingOptions(saleId).stream()
                .map(assembler::toPricingOptionResponse)
                .toList();
        return Result.success(options);
    }

    @Operation(summary = "查询未支付订单列表")
    @GetMapping("/unpaid")
    public Result<SalePageResponse<UnpaidSaleResponse>> unpaid(
            @RequestParam(required = false) SaleStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long pageNum,
            @RequestParam(defaultValue = "10") long pageSize
    ) {
        PageResult<Sale> page = saleAppService.findUnpaid(status, keyword, pageNum, pageSize);
        return Result.success(assembler.toPageResponse(page));
    }

    @Operation(summary = "查询订单详情")
    @GetMapping("/{saleId}")
    public Result<SaleResponse> get(@PathVariable Long saleId) {
        return Result.success(assembler.toResponse(saleAppService.getById(saleId)));
    }
}
