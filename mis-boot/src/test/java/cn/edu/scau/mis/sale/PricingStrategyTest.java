package cn.edu.scau.mis.sale;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.pricing.BestPriceCompositeStrategy;
import cn.edu.scau.mis.sale.domain.pricing.FixedDiscountPricingStrategy;
import cn.edu.scau.mis.sale.domain.pricing.FullReductionPricingStrategy;
import cn.edu.scau.mis.sale.domain.pricing.PricingContext;
import cn.edu.scau.mis.sale.domain.pricing.PricingResult;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PricingStrategyTest {

    private final FixedDiscountPricingStrategy fixedDiscount =
            new FixedDiscountPricingStrategy(new BigDecimal("0.90"));
    private final FullReductionPricingStrategy fullReduction = new FullReductionPricingStrategy(
            Money.yuan(new BigDecimal("100.00")),
            Money.yuan(new BigDecimal("20.00")),
            LocalDate.of(2026, 12, 1),
            LocalDate.of(2027, 2, 28)
    );

    @Test
    void fixedDiscountShouldCalculateRoundedDiscountAndPayable() {
        PricingResult result = fixedDiscount.calculate(
                new PricingContext(Money.yuan(new BigDecimal("136.00")), at("2026-12-16T10:00:00"))
        );

        assertEquals(new BigDecimal("13.60"), result.discountAmount().getAmount());
        assertEquals(new BigDecimal("122.40"), result.finalAmount().getAmount());
    }

    @Test
    void fullReductionShouldOnlyApplyInsideDateRangeAndAboveThreshold() {
        FullReductionPricingStrategy strategy = new FullReductionPricingStrategy(
                Money.yuan(new BigDecimal("1000.00")),
                Money.yuan(new BigDecimal("200.00")),
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31)
        );

        PricingResult valid = strategy.calculate(
                new PricingContext(Money.yuan(new BigDecimal("1200.00")), at("2026-12-16T10:00:00"))
        );
        PricingResult expired = strategy.calculate(
                new PricingContext(Money.yuan(new BigDecimal("1200.00")), at("2027-01-01T10:00:00"))
        );
        PricingResult belowThreshold = strategy.calculate(
                new PricingContext(Money.yuan(new BigDecimal("999.99")), at("2026-12-16T10:00:00"))
        );

        assertEquals(new BigDecimal("1000.00"), valid.finalAmount().getAmount());
        assertEquals(new BigDecimal("200.00"), valid.discountAmount().getAmount());
        assertFalse(strategy.isEffectiveAt(at("2027-01-01T10:00:00")));
        assertEquals(new BigDecimal("1200.00"), expired.finalAmount().getAmount());
        assertEquals(new BigDecimal("999.99"), belowThreshold.finalAmount().getAmount());
    }

    @Test
    void bestPriceCompositeShouldChooseLowestPayableAcrossAtomicStrategies() {
        BestPriceCompositeStrategy composite =
                new BestPriceCompositeStrategy(fixedDiscount, fullReduction);

        PricingResult fullReductionWins = composite.calculate(
                new PricingContext(Money.yuan(new BigDecimal("136.00")), at("2026-12-16T10:00:00"))
        );
        PricingResult fixedDiscountWins = composite.calculate(
                new PricingContext(Money.yuan(new BigDecimal("300.00")), at("2026-12-16T10:00:00"))
        );

        assertEquals(BestPriceCompositeStrategy.CODE, fullReductionWins.strategyCode());
        assertEquals(new BigDecimal("116.00"), fullReductionWins.finalAmount().getAmount());
        assertTrue(fullReductionWins.detail().contains("节假日满减"));
        assertEquals(new BigDecimal("270.00"), fixedDiscountWins.finalAmount().getAmount());
        assertTrue(fixedDiscountWins.detail().contains("折优惠"));
    }

    @Test
    void compositeShouldIgnoreExpiredChildAndStillUseValidDiscount() {
        BestPriceCompositeStrategy composite =
                new BestPriceCompositeStrategy(fixedDiscount, fullReduction);

        PricingResult result = composite.calculate(
                new PricingContext(Money.yuan(new BigDecimal("136.00")), at("2027-03-01T10:00:00"))
        );

        assertEquals(new BigDecimal("122.40"), result.finalAmount().getAmount());
        assertEquals(new BigDecimal("13.60"), result.discountAmount().getAmount());
        assertTrue(result.detail().contains("折优惠"));
    }

    private LocalDateTime at(String value) {
        return LocalDateTime.parse(value);
    }
}
