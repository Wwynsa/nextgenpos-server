package cn.edu.scau.mis.salereturn.interfaces.dto.response;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record ReturnableSaleResponse(
        Long saleId,
        String saleNo,
        BigDecimal totalAmount,
        LocalDateTime createdAt,
        List<ReturnableItemResponse> items
) {
}
