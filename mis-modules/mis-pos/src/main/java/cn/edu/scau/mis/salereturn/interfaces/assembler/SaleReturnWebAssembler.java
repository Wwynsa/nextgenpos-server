package cn.edu.scau.mis.salereturn.interfaces.assembler;

import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.salereturn.application.result.ReturnableSaleDetail;
import cn.edu.scau.mis.salereturn.application.result.SaleReturnDetail;
import cn.edu.scau.mis.salereturn.domain.ReturnableSaleSummary;
import cn.edu.scau.mis.salereturn.domain.SaleReturnItem;
import cn.edu.scau.mis.salereturn.interfaces.dto.response.ReturnItemResponse;
import cn.edu.scau.mis.salereturn.interfaces.dto.response.ReturnPageResponse;
import cn.edu.scau.mis.salereturn.interfaces.dto.response.ReturnableItemResponse;
import cn.edu.scau.mis.salereturn.interfaces.dto.response.ReturnableSaleResponse;
import cn.edu.scau.mis.salereturn.interfaces.dto.response.ReturnableSaleSummaryResponse;
import cn.edu.scau.mis.salereturn.interfaces.dto.response.SaleReturnResponse;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SaleReturnWebAssembler {

    public SaleReturnResponse toResponse(SaleReturnDetail detail) {
        return new SaleReturnResponse(
                detail.saleReturn().getId(),
                detail.saleReturn().getReturnNo(),
                detail.sale().getId(),
                detail.sale().getSaleNo(),
                detail.saleReturn().getReason(),
                detail.saleReturn().getRefundAmount().getAmount(),
                detail.refund().getMethod(),
                detail.refund().getRefundedAt(),
                detail.saleReturn().getItems().stream()
                        .map(this::toReturnItemResponse)
                        .toList()
        );
    }

    public ReturnableSaleResponse toReturnableResponse(ReturnableSaleDetail detail) {
        return new ReturnableSaleResponse(
                detail.sale().getId(),
                detail.sale().getSaleNo(),
                detail.sale().getTotal().getAmount(),
                detail.sale().getCreatedAt(),
                detail.sale().getItems().stream()
                        .map(item -> toReturnableItemResponse(
                                item,
                                detail.returnedQuantities().getOrDefault(item.getId(), 0)
                        ))
                        .toList()
        );
    }

    public ReturnPageResponse<ReturnableSaleSummaryResponse> toPageResponse(
            PageResult<ReturnableSaleSummary> page
    ) {
        List<ReturnableSaleSummaryResponse> rows = page.records().stream()
                .map(item -> new ReturnableSaleSummaryResponse(
                        item.saleId(),
                        item.saleNo(),
                        item.totalAmount().getAmount(),
                        item.createdAt(),
                        item.returnableQuantity()
                ))
                .toList();
        return new ReturnPageResponse<>(
                rows,
                page.total(),
                page.pageNum(),
                page.pageSize()
        );
    }

    private ReturnItemResponse toReturnItemResponse(SaleReturnItem item) {
        return new ReturnItemResponse(
                item.getSaleItemId(),
                item.getProductId(),
                item.getProductName(),
                item.getPrice().getAmount(),
                item.getQuantity(),
                item.getRefundSubtotal().getAmount()
        );
    }

    private ReturnableItemResponse toReturnableItemResponse(
            SaleItem item,
            int returnedQuantity
    ) {
        return new ReturnableItemResponse(
                item.getId(),
                item.getProductId(),
                item.getProductName(),
                item.getPrice().getAmount(),
                item.getQuantity(),
                returnedQuantity,
                Math.max(0, item.getQuantity() - returnedQuantity)
        );
    }
}
