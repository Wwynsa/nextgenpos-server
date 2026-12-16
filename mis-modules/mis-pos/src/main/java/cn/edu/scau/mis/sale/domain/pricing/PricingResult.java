package cn.edu.scau.mis.sale.domain.pricing;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;

public record PricingResult(
        String strategyCode,
        String strategyName,
        Money originalAmount,
        Money discountAmount,
        Money finalAmount,
        String detail
) {
    public static final String ORIGINAL_CODE = "ORIGINAL";
    public static final String ORIGINAL_NAME = "不使用优惠";

    public PricingResult {
        if (strategyCode == null || strategyCode.isBlank()
                || strategyName == null || strategyName.isBlank()) {
            throw new SaleDomainException("优惠策略编码和名称不能为空");
        }
        if (originalAmount == null || discountAmount == null || finalAmount == null) {
            throw new SaleDomainException("定价结果金额不能为空");
        }
        if (discountAmount.getAmount().signum() < 0 || finalAmount.getAmount().signum() < 0) {
            throw new SaleDomainException("优惠金额和应付金额不能为负数");
        }
        if (originalAmount.subtract(discountAmount).compareTo(finalAmount) != 0) {
            throw new SaleDomainException("原始金额、优惠金额与最终金额不一致");
        }
    }

    public static PricingResult original(Money originalAmount) {
        return new PricingResult(
                ORIGINAL_CODE,
                ORIGINAL_NAME,
                originalAmount,
                Money.zero(),
                originalAmount,
                "按商品原价结算"
        );
    }
}
