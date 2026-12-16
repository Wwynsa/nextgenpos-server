package cn.edu.scau.mis.sale.domain.sale;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.pricing.PricingResult;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Sale {

    private Long id;
    private final String saleNo;
    private final List<SaleItem> items;
    private Money originalTotal;
    private Money total;
    private PricingResult pricing;
    private Money finalPaymentAmount;
    private SaleStatus status;
    private final LocalDateTime createdAt;

    private Sale(
            Long id,
            String saleNo,
            List<SaleItem> items,
            Money originalTotal,
            Money total,
            PricingResult pricing,
            Money finalPaymentAmount,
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
        this.originalTotal = originalTotal == null ? Money.zero() : originalTotal;
        this.total = total == null ? Money.zero() : total;
        this.pricing = pricing == null ? PricingResult.original(this.total) : pricing;
        this.finalPaymentAmount = finalPaymentAmount;
        this.status = status;
        this.createdAt = createdAt;
    }

    public static Sale newSale(String saleNo, LocalDateTime createdAt) {
        return new Sale(
                null,
                saleNo,
                List.of(),
                Money.zero(),
                Money.zero(),
                PricingResult.original(Money.zero()),
                null,
                SaleStatus.PENDING,
                createdAt
        );
    }

    public static Sale restore(
            Long id,
            String saleNo,
            List<SaleItem> items,
            Money total,
            SaleStatus status,
            LocalDateTime createdAt
    ) {
        return new Sale(
                id,
                saleNo,
                items,
                total,
                total,
                PricingResult.original(total),
                status == SaleStatus.PAID ? total : null,
                status,
                createdAt
        );
    }

    public static Sale restore(
            Long id,
            String saleNo,
            List<SaleItem> items,
            Money originalTotal,
            Money total,
            PricingResult pricing,
            Money finalPaymentAmount,
            SaleStatus status,
            LocalDateTime createdAt
    ) {
        return new Sale(
                id,
                saleNo,
                items,
                originalTotal,
                total,
                pricing,
                finalPaymentAmount,
                status,
                createdAt
        );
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
        originalTotal = calculateTotal();
        total = originalTotal;
        pricing = PricingResult.original(originalTotal);
        finalPaymentAmount = null;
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
        originalTotal = calculateTotal();
        total = originalTotal;
        pricing = PricingResult.original(originalTotal);
        finalPaymentAmount = null;
        status = SaleStatus.ENDED;
    }

    public void applyPricing(PricingResult result) {
        requirePayable();
        if (result == null) {
            throw new SaleDomainException("优惠计算结果不能为空");
        }
        if (result.originalAmount().compareTo(originalTotal) != 0) {
            throw new SaleDomainException("优惠计算使用的原始金额与订单不一致");
        }
        this.pricing = result;
        this.total = result.finalAmount();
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
        finalPaymentAmount = payment.getAmount();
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

    public Money getOriginalTotal() {
        return originalTotal;
    }

    public PricingResult getPricing() {
        return pricing;
    }

    public Money getFinalPaymentAmount() {
        return finalPaymentAmount == null ? total : finalPaymentAmount;
    }

    public SaleStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
