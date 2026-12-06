package cn.edu.scau.mis.salereturn.domain;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.salereturn.domain.exception.ReturnDomainException;

import java.time.LocalDateTime;
import java.util.List;

public class SaleReturn {

    private Long id;
    private final String returnNo;
    private final Long saleId;
    private final List<SaleReturnItem> items;
    private final Money refundAmount;
    private final String reason;
    private final LocalDateTime createdAt;

    private SaleReturn(
            Long id,
            String returnNo,
            Long saleId,
            List<SaleReturnItem> items,
            Money refundAmount,
            String reason,
            LocalDateTime createdAt
    ) {
        if (saleId == null) {
            throw new ReturnDomainException("原销售单不能为空");
        }
        if (items == null || items.isEmpty()) {
            throw new ReturnDomainException("退货明细不能为空");
        }
        if (reason == null || reason.isBlank()) {
            throw new ReturnDomainException("退货原因不能为空");
        }
        this.id = id;
        this.returnNo = returnNo;
        this.saleId = saleId;
        this.items = List.copyOf(items);
        this.refundAmount = refundAmount == null ? calculateRefundAmount() : refundAmount;
        this.reason = reason.trim();
        this.createdAt = createdAt;
    }

    public static SaleReturn create(
            String returnNo,
            Long saleId,
            List<SaleReturnItem> items,
            String reason,
            LocalDateTime createdAt
    ) {
        return new SaleReturn(null, returnNo, saleId, items, null, reason, createdAt);
    }

    public static SaleReturn restore(
            Long id,
            String returnNo,
            Long saleId,
            List<SaleReturnItem> items,
            Money refundAmount,
            String reason,
            LocalDateTime createdAt
    ) {
        return new SaleReturn(
                id,
                returnNo,
                saleId,
                items,
                refundAmount,
                reason,
                createdAt
        );
    }

    public Money calculateRefundAmount() {
        return items.stream()
                .map(SaleReturnItem::getRefundSubtotal)
                .reduce(Money.zero(), Money::add);
    }

    public void assignPersistenceId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public String getReturnNo() {
        return returnNo;
    }

    public Long getSaleId() {
        return saleId;
    }

    public List<SaleReturnItem> getItems() {
        return items;
    }

    public Money getRefundAmount() {
        return refundAmount;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
