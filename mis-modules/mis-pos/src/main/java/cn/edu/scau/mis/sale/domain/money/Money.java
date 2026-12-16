package cn.edu.scau.mis.sale.domain.money;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.Objects;

public final class Money {

    public static final String CNY = "CNY";
    public static final int SCALE = 2;

    private final BigDecimal amount;
    private final String currency;

    private Money(BigDecimal amount, String currency) {
        if (amount == null) {
            throw new SaleDomainException("金额不能为空");
        }
        if (amount.signum() < 0) {
            throw new SaleDomainException("金额不能为负数");
        }
        if (currency == null || currency.isBlank()) {
            throw new SaleDomainException("币种不能为空");
        }
        this.amount = amount.setScale(SCALE, RoundingMode.HALF_UP);
        this.currency = currency.toUpperCase(Locale.ROOT);
    }

    public static Money yuan(BigDecimal amount) {
        return new Money(amount, CNY);
    }

    public static Money zero() {
        return yuan(BigDecimal.ZERO);
    }

    public Money add(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money subtract(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    public Money multiply(int quantity) {
        if (quantity <= 0) {
            throw new SaleDomainException("数量必须为正整数");
        }
        return new Money(amount.multiply(BigDecimal.valueOf(quantity)), currency);
    }

    public Money multiply(BigDecimal factor) {
        if (factor == null || factor.signum() < 0) {
            throw new SaleDomainException("金额系数必须为非负数");
        }
        return new Money(amount.multiply(factor), currency);
    }

    public boolean isAtLeast(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount) >= 0;
    }

    public int compareTo(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount);
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    private void requireSameCurrency(Money other) {
        if (other == null) {
            throw new SaleDomainException("比较金额不能为空");
        }
        if (!currency.equals(other.currency)) {
            throw new SaleDomainException("币种不一致，不能直接运算");
        }
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Money other)) {
            return false;
        }
        return currency.equals(other.currency) && amount.compareTo(other.amount) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(amount.stripTrailingZeros(), currency);
    }

    @Override
    public String toString() {
        return amount.toPlainString() + " " + currency;
    }
}
