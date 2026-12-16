package cn.edu.scau.mis.sale.interfaces.dto.response;

import java.math.BigDecimal;

public record PricingOptionResponse(
        String strategyCode,
        String strategyName,
        BigDecimal originalAmount,
        BigDecimal discountAmount,
        BigDecimal finalAmount,
        String detail
) {
}
