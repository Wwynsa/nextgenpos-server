package cn.edu.scau.mis.sale.domain.pricing;

import java.time.LocalDateTime;

public interface PricingStrategy {

    String code();

    String name();

    boolean isEffectiveAt(LocalDateTime pricingTime);

    PricingResult calculate(PricingContext context);
}
