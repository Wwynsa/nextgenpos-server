package cn.edu.scau.mis.sale.domain.sale;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;

import java.time.LocalDateTime;

public class Payment {

    public static final String CASH = "CASH";

    private Long id;
    private final Long saleId;
    private final String method;
    private final Money amount;
    private final Money tendered;
    private final Money change;
    private final LocalDateTime paidAt;

    private Payment(
            Long id,
            Long saleId,
            String method,
            Money amount,
            Money tendered,
            Money change,
            LocalDateTime paidAt
    ) {
        if (saleId == null) {
            throw new SaleDomainException("支付必须关联销售单");
        }
        if (amount == null || tendered == null || change == null) {
            throw new SaleDomainException("支付金额不能为空");
        }
        if (paidAt == null) {
            throw new SaleDomainException("支付时间不能为空");
        }
        this.id = id;
        this.saleId = saleId;
        this.method = CASH;
        this.amount = amount;
        this.tendered = tendered;
        this.change = change;
        this.paidAt = paidAt;
    }

    public static Payment cash(Long saleId, Money amount, Money tendered, LocalDateTime paidAt) {
        if (!tendered.isAtLeast(amount)) {
            throw new SaleDomainException("实收金额不足");
        }
        return new Payment(null, saleId, CASH, amount, tendered, tendered.subtract(amount), paidAt);
    }

    public static Payment restore(
            Long id,
            Long saleId,
            String method,
            Money amount,
            Money tendered,
            Money change,
            LocalDateTime paidAt
    ) {
        if (!CASH.equals(method)) {
            throw new SaleDomainException("本系统仅支持现金支付");
        }
        return new Payment(id, saleId, method, amount, tendered, change, paidAt);
    }

    public void assignPersistenceId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public Long getSaleId() {
        return saleId;
    }

    public String getMethod() {
        return method;
    }

    public Money getAmount() {
        return amount;
    }

    public Money getTendered() {
        return tendered;
    }

    public Money getChange() {
        return change;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}
