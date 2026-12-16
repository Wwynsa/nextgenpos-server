package cn.edu.scau.mis.sale.domain.pricing;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public class FixedDiscountPricingStrategy implements PricingStrategy {

    public static final String CODE = "FIXED_DISCOUNT";

    private final BigDecimal discountRate;

    public FixedDiscountPricingStrategy(BigDecimal discountRate) {
        if (discountRate == null
                || discountRate.signum() <= 0
                || discountRate.compareTo(BigDecimal.ONE) > 0) {
            throw new SaleDomainException("固定折扣率必须在 0 到 1 之间");
        }
        this.discountRate = discountRate;
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String name() {
        BigDecimal display = discountRate.multiply(BigDecimal.TEN).setScale(1, RoundingMode.HALF_UP);
        return display.stripTrailingZeros().toPlainString() + " 折优惠";
    }

    @Override
    public boolean isEffectiveAt(LocalDateTime pricingTime) {
        return true;
    }

    @Override
    public PricingResult calculate(PricingContext context) {
        Money original = context.originalAmount();
        Money finalAmount = original.multiply(discountRate);
        Money discount = original.subtract(finalAmount);
        return new PricingResult(
                code(),
                name(),
                original,
                discount,
                finalAmount,
                "按原价的 " + discountRate.setScale(2, RoundingMode.HALF_UP) + " 结算"
        );
    }
}
