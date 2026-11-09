package cn.edu.scau.mis.sale.domain.event;

import cn.edu.scau.mis.sale.domain.money.Money;

import java.time.LocalDateTime;

public record SalePaidEvent(
        Long saleId,
        String saleNo,
        Money totalAmount,
        LocalDateTime paidAt
) {
}
