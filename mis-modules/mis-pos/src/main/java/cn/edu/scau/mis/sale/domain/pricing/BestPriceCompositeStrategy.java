package cn.edu.scau.mis.sale.domain.pricing;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class BestPriceCompositeStrategy implements PricingStrategy {

    public static final String CODE = "BEST_PRICE";

    private final List<PricingStrategy> strategies = new ArrayList<>();

    public BestPriceCompositeStrategy(List<PricingStrategy> strategies) {
        if (strategies == null || strategies.isEmpty()) {
            throw new SaleDomainException("组合定价策略至少需要一个原子策略");
        }
        this.strategies.addAll(strategies);
    }

    public BestPriceCompositeStrategy(PricingStrategy... strategies) {
        this(List.of(strategies));
    }

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String name() {
        return "二选一最低应付";
    }

    @Override
    public boolean isEffectiveAt(LocalDateTime pricingTime) {
        return strategies.stream().anyMatch(strategy -> strategy.isEffectiveAt(pricingTime));
    }

    @Override
    public PricingResult calculate(PricingContext context) {
        List<PricingResult> results = strategies.stream()
                .filter(strategy -> strategy.isEffectiveAt(context.pricedAt()))
                .map(strategy -> strategy.calculate(context))
                .toList();
        if (results.isEmpty()) {
            return PricingResult.original(context.originalAmount());
        }
        PricingResult best = results.stream()
                .min(Comparator.comparing(result -> result.finalAmount().getAmount()))
                .orElseThrow();
        return new PricingResult(
                code(),
                name(),
                best.originalAmount(),
                best.discountAmount(),
                best.finalAmount(),
                "自动选择 " + best.strategyName() + "，" + best.detail()
        );
    }

    public List<PricingStrategy> getStrategies() {
        return List.copyOf(strategies);
    }
}
