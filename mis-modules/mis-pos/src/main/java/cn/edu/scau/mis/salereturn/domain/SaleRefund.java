package cn.edu.scau.mis.salereturn.domain;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.salereturn.domain.exception.ReturnDomainException;

import java.time.LocalDateTime;

public class SaleRefund {

    public static final String CASH = "CASH";

    private Long id;
    private final Long returnId;
    private final Long saleId;
    private final String method;
    private final Money amount;
    private final LocalDateTime refundedAt;

    private SaleRefund(
            Long id,
            Long returnId,
            Long saleId,
            Money amount,
            LocalDateTime refundedAt
    ) {
        if (returnId == null || saleId == null) {
            throw new ReturnDomainException("退款必须关联退货单和销售单");
        }
        this.id = id;
        this.returnId = returnId;
        this.saleId = saleId;
        this.method = CASH;
        this.amount = amount;
        this.refundedAt = refundedAt;
    }

    public static SaleRefund cash(
            Long returnId,
            Long saleId,
            Money amount,
            LocalDateTime refundedAt
    ) {
        return new SaleRefund(null, returnId, saleId, amount, refundedAt);
    }

    public void assignPersistenceId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public Long getReturnId() {
        return returnId;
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

    public LocalDateTime getRefundedAt() {
        return refundedAt;
    }
}
