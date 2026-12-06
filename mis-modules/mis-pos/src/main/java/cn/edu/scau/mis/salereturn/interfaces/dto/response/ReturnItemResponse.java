package cn.edu.scau.mis.salereturn.interfaces.dto.response;

import java.math.BigDecimal;

public record ReturnItemResponse(
        Long saleItemId,
        Long productId,
        String productName,
        BigDecimal price,
        Integer quantity,
        BigDecimal refundSubtotal
) {
}
