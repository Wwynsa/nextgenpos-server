package cn.edu.scau.mis.sale.interfaces.dto.response;

import java.math.BigDecimal;

public record SaleItemResponse(
        Long itemId,
        Long productId,
        String productName,
        BigDecimal price,
        Integer quantity,
        BigDecimal subtotal
) {
}
