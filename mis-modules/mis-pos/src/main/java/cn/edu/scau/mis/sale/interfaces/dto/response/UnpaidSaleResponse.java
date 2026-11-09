package cn.edu.scau.mis.sale.interfaces.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record UnpaidSaleResponse(
        Long saleId,
        String saleNo,
        String status,
        LocalDateTime createdAt,
        int itemCount,
        String itemSummary,
        BigDecimal totalAmount
) {
}
