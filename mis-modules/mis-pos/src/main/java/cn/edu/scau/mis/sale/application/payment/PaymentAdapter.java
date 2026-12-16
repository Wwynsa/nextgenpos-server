package cn.edu.scau.mis.sale.application.payment;

import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;

/**
 * 支付系统使用的统一目标接口。新增支付方式时实现该接口并注册为 Spring Bean。
 */
public interface PaymentAdapter {

    PaymentMethod method();

    PaymentAttempt start(PaymentCommand command);

    PaymentAttempt confirm(PaymentCommand command);
}
