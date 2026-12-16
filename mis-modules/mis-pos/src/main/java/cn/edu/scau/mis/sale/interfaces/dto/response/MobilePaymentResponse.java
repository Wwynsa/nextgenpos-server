package cn.edu.scau.mis.sale.interfaces.dto.response;

import java.math.BigDecimal;

public record MobilePaymentResponse(
        Long saleId,
        String saleNo,
        String method,
        String state,
        String paymentOrderNo,
        String qrCode,
        String paymentUrl,
        BigDecimal amount,
        String message
) {
}
