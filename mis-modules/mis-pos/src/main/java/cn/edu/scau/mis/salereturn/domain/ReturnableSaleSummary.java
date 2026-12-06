package cn.edu.scau.mis.salereturn.domain;

import cn.edu.scau.mis.sale.domain.money.Money;

import java.time.LocalDateTime;

public record ReturnableSaleSummary(
        Long saleId,
        String saleNo,
        Money totalAmount,
        LocalDateTime createdAt,
        int returnableQuantity
) {
}
