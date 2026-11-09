package cn.edu.scau.mis.sale.interfaces.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record SaleResponse(
        Long saleId,
        String saleNo,
        String status,
        BigDecimal totalAmount,
        LocalDateTime createdAt,
        boolean canAcceptItems,
        boolean canEnd,
        boolean canPay,
        List<SaleItemResponse> items,
        PaymentResponse payment
) {
}
