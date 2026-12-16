package cn.edu.scau.mis.sale.application.pricing;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.pricing.BestPriceCompositeStrategy;
import cn.edu.scau.mis.sale.domain.pricing.FixedDiscountPricingStrategy;
import cn.edu.scau.mis.sale.domain.pricing.FullReductionPricingStrategy;
import cn.edu.scau.mis.sale.domain.pricing.PricingContext;
import cn.edu.scau.mis.sale.domain.pricing.PricingResult;
import cn.edu.scau.mis.sale.domain.pricing.PricingStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
public class PricingStrategyCatalog {

    private final PricingProperties properties;

    public List<PricingResult> options(Money originalAmount, LocalDateTime pricingTime) {
        PricingContext context = new PricingContext(originalAmount, pricingTime);
        List<PricingStrategy> atomics = atomicStrategies();
        List<PricingResult> options = new ArrayList<>();
        options.add(PricingResult.original(originalAmount));
        for (PricingStrategy strategy : atomics) {
            if (!strategy.isEffectiveAt(pricingTime)) {
                continue;
            }
            PricingResult result = strategy.calculate(context);
            if (result.discountAmount().getAmount().signum() > 0) {
                options.add(result);
            }
        }
        PricingResult best = new BestPriceCompositeStrategy(atomics).calculate(context);
        if (best.discountAmount().getAmount().signum() > 0) {
            options.add(best);
        }
        return List.copyOf(options);
    }

    public PricingResult resolve(
            String strategyCode,
            Money originalAmount,
            LocalDateTime pricingTime
    ) {
        if (strategyCode == null || strategyCode.isBlank()
                || PricingResult.ORIGINAL_CODE.equals(strategyCode)) {
            return PricingResult.original(originalAmount);
        }
        PricingContext context = new PricingContext(originalAmount, pricingTime);
        List<PricingStrategy> atomics = atomicStrategies();
        if (BestPriceCompositeStrategy.CODE.equals(strategyCode)) {
            return new BestPriceCompositeStrategy(atomics).calculate(context);
        }
        PricingStrategy selected = atomics.stream()
                .filter(strategy -> strategy.code().equals(strategyCode))
                .findFirst()
                .orElseThrow(() -> new SaleDomainException(400, "不存在的优惠策略: " + strategyCode));
        if (!selected.isEffectiveAt(pricingTime)) {
            throw new SaleDomainException(409, "优惠活动当前不在有效期内，请重新选择");
        }
        PricingResult result = selected.calculate(context);
        if (result.discountAmount().getAmount().signum() == 0) {
            throw new SaleDomainException(409, result.detail());
        }
        return result;
    }

    public List<PricingStrategy> atomicStrategies() {
        FixedDiscountPricingStrategy fixed =
                new FixedDiscountPricingStrategy(properties.getFixedDiscountRate());
        FullReductionPricingStrategy fullReduction = new FullReductionPricingStrategy(
                Money.yuan(properties.getFullReductionThreshold()),
                Money.yuan(properties.getFullReductionAmount()),
                properties.getFullReductionStartsOn(),
                properties.getFullReductionEndsOn()
        );
        return List.of(fixed, fullReduction);
    }
}
