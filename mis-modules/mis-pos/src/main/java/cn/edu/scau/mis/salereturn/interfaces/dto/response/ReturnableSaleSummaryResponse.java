package cn.edu.scau.mis.salereturn.interfaces.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReturnableSaleSummaryResponse(
        Long saleId,
        String saleNo,
        BigDecimal totalAmount,
        LocalDateTime createdAt,
        Integer returnableQuantity
) {
}
