package cn.edu.scau.mis.sale.application.result;

import cn.edu.scau.mis.sale.application.payment.PaymentAttempt;

public record PaymentFlowDetail(
        SaleDetail saleDetail,
        PaymentAttempt attempt
) {
}
