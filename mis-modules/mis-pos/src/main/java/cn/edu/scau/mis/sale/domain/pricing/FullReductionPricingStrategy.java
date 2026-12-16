package cn.edu.scau.mis.sale.domain.pricing;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class FullReductionPricingStrategy implements PricingStrategy {

    public static final String CODE = "FULL_REDUCTION";

    private final Money threshold;
    private final Money reduction;
    private final LocalDate startsOn;
    private final LocalDate endsOn;

    public FullReductionPricingStrategy(
            Money threshold,
            Money reduction,
            LocalDate startsOn,
            LocalDate endsOn
    ) {
        if (threshold == null || reduction == null) {
            throw new SaleDomainException("满减门槛和优惠金额不能为空");
        }
        if (threshold.getAmount().signum() <= 0 || reduction.getAmount().signum() <= 0) {
            throw new SaleDomainException("满减门槛和优惠金额必须大于零");
        }
        if (reduction.compareTo(threshold) > 0) {
            throw new SaleDomainException("满减金额不能大于满减门槛");
        }
        if (startsOn == null || endsOn == null || endsOn.isBefore(startsOn)) {
            throw new SaleDomainException("满减活动起止日期不合法");
        }
        this.threshold = threshold;
        this.reduction = reduction;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String name() {
        return "节假日满减（满" + plain(threshold) + "减" + plain(reduction) + "）";
    }

    @Override
    public boolean isEffectiveAt(LocalDateTime pricingTime) {
        LocalDate date = pricingTime.toLocalDate();
        return !date.isBefore(startsOn) && !date.isAfter(endsOn);
    }

    @Override
    public PricingResult calculate(PricingContext context) {
        Money original = context.originalAmount();
        if (!isEffectiveAt(context.pricedAt()) || original.compareTo(threshold) < 0) {
            return new PricingResult(
                    code(),
                    name(),
                    original,
                    Money.zero(),
                    original,
                    isEffectiveAt(context.pricedAt())
                            ? "订单金额未达到满减门槛"
                            : "当前不在满减活动有效期内"
            );
        }
        return new PricingResult(
                code(),
                name(),
                original,
                reduction,
                original.subtract(reduction),
                "已享受满减 " + plain(reduction) + " 元"
        );
    }

    public LocalDate getStartsOn() {
        return startsOn;
    }

    public LocalDate getEndsOn() {
        return endsOn;
    }

    private String plain(Money money) {
        return money.getAmount().stripTrailingZeros().toPlainString();
    }
}
