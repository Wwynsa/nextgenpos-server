package cn.edu.scau.mis.sale.application.payment;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;

public record PaymentCommand(
        Long saleId,
        String saleNo,
        Money payable,
        PaymentMethod method,
        Money cashTendered
) {
}
