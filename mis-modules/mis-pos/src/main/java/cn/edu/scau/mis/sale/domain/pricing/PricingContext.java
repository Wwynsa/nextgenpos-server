package cn.edu.scau.mis.sale.domain.pricing;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;

import java.time.LocalDateTime;

public record PricingContext(Money originalAmount, LocalDateTime pricedAt) {

    public PricingContext {
        if (originalAmount == null || originalAmount.getAmount().signum() < 0) {
            throw new SaleDomainException("订单原始金额不能为空且不能为负数");
        }
        if (pricedAt == null) {
            throw new SaleDomainException("定价时间不能为空");
        }
    }
}
