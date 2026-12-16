package cn.edu.scau.mis.sale.interfaces.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponse(
        String method,
        String paymentOrderNo,
        String channelTradeNo,
        BigDecimal amount,
        BigDecimal cashTendered,
        BigDecimal changeAmount,
        LocalDateTime paidAt
) {
}
