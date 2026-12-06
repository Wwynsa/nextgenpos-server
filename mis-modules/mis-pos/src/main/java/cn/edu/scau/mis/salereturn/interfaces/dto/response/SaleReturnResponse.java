package cn.edu.scau.mis.salereturn.interfaces.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SaleReturnResponse(
        Long returnId,
        String returnNo,
        Long saleId,
        String saleNo,
        String reason,
        BigDecimal refundAmount,
        String refundMethod,
        LocalDateTime refundedAt,
        List<ReturnItemResponse> items
) {
}
