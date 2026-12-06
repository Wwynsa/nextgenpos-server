package cn.edu.scau.mis.salereturn.interfaces.dto.response;

import java.math.BigDecimal;

public record ReturnableItemResponse(
        Long saleItemId,
        Long productId,
        String productName,
        BigDecimal price,
        Integer purchasedQuantity,
        Integer returnedQuantity,
        Integer returnableQuantity
) {
}
