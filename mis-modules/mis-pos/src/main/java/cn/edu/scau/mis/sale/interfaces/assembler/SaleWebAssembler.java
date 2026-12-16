package cn.edu.scau.mis.sale.interfaces.assembler;

import cn.edu.scau.mis.sale.application.result.SaleDetail;
import cn.edu.scau.mis.sale.application.result.PaymentFlowDetail;
import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.sale.domain.sale.Payment;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.sale.domain.sale.SaleStatus;
import cn.edu.scau.mis.sale.domain.pricing.PricingResult;
import cn.edu.scau.mis.sale.interfaces.dto.response.PaymentResponse;
import cn.edu.scau.mis.sale.interfaces.dto.response.MobilePaymentResponse;
import cn.edu.scau.mis.sale.interfaces.dto.response.PricingOptionResponse;
import cn.edu.scau.mis.sale.interfaces.dto.response.SaleItemResponse;
import cn.edu.scau.mis.sale.interfaces.dto.response.SalePageResponse;
import cn.edu.scau.mis.sale.interfaces.dto.response.SaleResponse;
import cn.edu.scau.mis.sale.interfaces.dto.response.UnpaidSaleResponse;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class SaleWebAssembler {

    public SaleResponse toResponse(SaleDetail detail) {
        Sale sale = detail.sale();
        return new SaleResponse(
                sale.getId(),
                sale.getSaleNo(),
                sale.getStatus().name(),
                sale.getOriginalTotal().getAmount(),
                sale.getTotal().getAmount(),
                sale.getPricing().strategyCode(),
                sale.getPricing().strategyName(),
                sale.getPricing().discountAmount().getAmount(),
                sale.getPricing().finalAmount().getAmount(),
                sale.getFinalPaymentAmount().getAmount(),
                sale.getCreatedAt(),
                sale.getStatus() == SaleStatus.PENDING,
                sale.getStatus() == SaleStatus.PENDING && !sale.getItems().isEmpty(),
                sale.getStatus() == SaleStatus.ENDED,
                sale.getItems().stream().map(this::toItemResponse).toList(),
                detail.optionalPayment().map(this::toPaymentResponse).orElse(null)
        );
    }

    public SalePageResponse<UnpaidSaleResponse> toPageResponse(PageResult<Sale> page) {
        List<UnpaidSaleResponse> records = page.records().stream()
                .map(this::toUnpaidResponse)
                .toList();
        return new SalePageResponse<>(records, page.total(), page.pageNum(), page.pageSize());
    }

    public MobilePaymentResponse toMobilePaymentResponse(PaymentFlowDetail detail) {
        SaleDetail saleDetail = detail.saleDetail();
        return new MobilePaymentResponse(
                saleDetail.sale().getId(),
                saleDetail.sale().getSaleNo(),
                detail.attempt().method().name(),
                detail.attempt().status().name(),
                detail.attempt().paymentNo(),
                detail.attempt().qrCode(),
                detail.attempt().paymentUrl(),
                detail.attempt().amount().getAmount(),
                detail.attempt().message()
        );
    }

    public PricingOptionResponse toPricingOptionResponse(PricingResult result) {
        return new PricingOptionResponse(
                result.strategyCode(),
                result.strategyName(),
                result.originalAmount().getAmount(),
                result.discountAmount().getAmount(),
                result.finalAmount().getAmount(),
                result.detail()
        );
    }

    private SaleItemResponse toItemResponse(SaleItem item) {
        return new SaleItemResponse(
                item.getId(),
                item.getProductId(),
                item.getProductName(),
                item.getPrice().getAmount(),
                item.getQuantity(),
                item.getSubtotal().getAmount()
        );
    }

    private PaymentResponse toPaymentResponse(Payment payment) {
        return new PaymentResponse(
                payment.getMethod().name(),
                payment.getPaymentNo(),
                payment.getChannelTradeNo(),
                payment.getAmount().getAmount(),
                payment.getTendered().getAmount(),
                payment.getChange().getAmount(),
                payment.getPaidAt()
        );
    }

    private UnpaidSaleResponse toUnpaidResponse(Sale sale) {
        int itemCount = sale.getItems().stream().mapToInt(SaleItem::getQuantity).sum();
        String summary = sale.getItems().stream()
                .limit(3)
                .map(SaleItem::getProductName)
                .collect(Collectors.joining("、"));
        if (sale.getItems().size() > 3) {
            summary += " 等";
        }
        return new UnpaidSaleResponse(
                sale.getId(),
                sale.getSaleNo(),
                sale.getStatus().name(),
                sale.getCreatedAt(),
                itemCount,
                summary,
                sale.getTotal().getAmount()
        );
    }
}
