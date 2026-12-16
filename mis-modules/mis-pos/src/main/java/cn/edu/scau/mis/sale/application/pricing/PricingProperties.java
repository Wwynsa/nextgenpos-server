package cn.edu.scau.mis.sale.application.pricing;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Component
@ConfigurationProperties(prefix = "pricing")
public class PricingProperties {

    private BigDecimal fixedDiscountRate = new BigDecimal("0.90");
    private BigDecimal fullReductionThreshold = new BigDecimal("100.00");
    private BigDecimal fullReductionAmount = new BigDecimal("20.00");
    private LocalDate fullReductionStartsOn = LocalDate.of(2026, 12, 1);
    private LocalDate fullReductionEndsOn = LocalDate.of(2027, 2, 28);
}
