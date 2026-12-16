package cn.edu.scau.mis.sale.domain.sale;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Sale {

    private Long id;
    private final String saleNo;
    private final List<SaleItem> items;
    private Money total;
    private SaleStatus status;
    private final LocalDateTime createdAt;

    private Sale(
            Long id,
            String saleNo,
            List<SaleItem> items,
            Money total,
            SaleStatus status,
            LocalDateTime createdAt
    ) {
        if (saleNo == null || saleNo.isBlank()) {
            throw new SaleDomainException("销售单号不能为空");
        }
        if (status == null) {
            throw new SaleDomainException("销售状态不能为空");
        }
        if (createdAt == null) {
            throw new SaleDomainException("创建时间不能为空");
        }
        this.id = id;
        this.saleNo = saleNo;
        this.items = new ArrayList<>(items == null ? List.of() : items);
        this.total = total == null ? Money.zero() : total;
        this.status = status;
        this.createdAt = createdAt;
    }

    public static Sale newSale(String saleNo, LocalDateTime createdAt) {
        return new Sale(null, saleNo, List.of(), Money.zero(), SaleStatus.PENDING, createdAt);
    }

    public static Sale restore(
            Long id,
            String saleNo,
            List<SaleItem> items,
            Money total,
            SaleStatus status,
            LocalDateTime createdAt
    ) {
        return new Sale(id, saleNo, items, total, status, createdAt);
    }

    public void addItem(SaleItem item) {
        requirePending("订单已结束，不能再添加商品");
        if (item == null) {
            throw new SaleDomainException("商品明细不能为空");
        }
        items.stream()
                .filter(existing -> existing.sameProductAndPrice(item.getProductId(), item.getPrice()))
                .findFirst()
                .ifPresentOrElse(
                        existing -> existing.increaseQuantity(item.getQuantity()),
                        () -> items.add(item)
                );
        total = calculateTotal();
    }

    public Money calculateTotal() {
        return items.stream()
                .map(SaleItem::calculateSubTotal)
                .reduce(Money.zero(), Money::add);
    }

    public void end() {
        requirePending("订单已结束，不能重复结束");
        if (items.isEmpty()) {
            throw new SaleDomainException("购物清单不能为空");
        }
        total = calculateTotal();
        status = SaleStatus.ENDED;
    }

    public Payment makePayment(Money cashTendered) {
        if (cashTendered == null) {
            throw new SaleDomainException("实收金额不能为空");
        }
        requirePayable();
        if (id == null) {
            throw new SaleDomainException("销售单尚未持久化");
        }
        if (!cashTendered.isAtLeast(total)) {
            throw new SaleDomainException(
                    "实收金额不足：应付 " + total.getAmount().toPlainString()
                            + " 元，实收 " + cashTendered.getAmount().toPlainString() + " 元"
            );
        }
        Payment payment = Payment.cash(id, saleNo, total, cashTendered, LocalDateTime.now());
        completePayment(payment);
        return payment;
    }

    public void completePayment(Payment payment) {
        requirePayable();
        if (id == null) {
            throw new SaleDomainException("销售单尚未持久化");
        }
        if (payment == null) {
            throw new SaleDomainException("支付记录不能为空");
        }
        if (!id.equals(payment.getSaleId())) {
            throw new SaleDomainException("支付记录与销售单不匹配");
        }
        if (payment.getAmount().compareTo(total) != 0) {
            throw new SaleDomainException("支付金额与销售单应付金额不一致");
        }
        status = SaleStatus.PAID;
    }

    public void ensurePayable() {
        requirePayable();
    }

    private void requirePayable() {
        if (status != SaleStatus.ENDED) {
            if (status == SaleStatus.PENDING) {
                throw new SaleDomainException("订单尚未结束，不能支付");
            }
            throw new SaleDomainException("订单已支付，不能重复支付");
        }
    }

    public void assignPersistenceId(Long id) {
        this.id = id;
    }

    private void requirePending(String message) {
        if (status != SaleStatus.PENDING) {
            throw new SaleDomainException(message);
        }
    }

    public Long getId() {
        return id;
    }

    public String getSaleNo() {
        return saleNo;
    }

    public List<SaleItem> getItems() {
        return List.copyOf(items);
    }

    public Money getTotal() {
        return total;
    }

    public SaleStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
