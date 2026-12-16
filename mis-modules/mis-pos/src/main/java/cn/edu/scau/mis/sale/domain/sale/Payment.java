package cn.edu.scau.mis.sale.domain.sale;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;

import java.time.LocalDateTime;

public class Payment {

    private Long id;
    private final Long saleId;
    private final PaymentMethod method;
    private final Money amount;
    private final Money tendered;
    private final Money change;
    private final String paymentNo;
    private final String channelTradeNo;
    private final LocalDateTime paidAt;

    private Payment(
            Long id,
            Long saleId,
            PaymentMethod method,
            Money amount,
            Money tendered,
            Money change,
            String paymentNo,
            String channelTradeNo,
            LocalDateTime paidAt
    ) {
        if (saleId == null) {
            throw new SaleDomainException("支付必须关联销售单");
        }
        if (method == null) {
            throw new SaleDomainException("支付方式不能为空");
        }
        if (amount == null || tendered == null || change == null) {
            throw new SaleDomainException("支付金额不能为空");
        }
        if (paymentNo == null || paymentNo.isBlank()) {
            throw new SaleDomainException("支付订单号不能为空");
        }
        if (paidAt == null) {
            throw new SaleDomainException("支付时间不能为空");
        }
        this.id = id;
        this.saleId = saleId;
        this.method = method;
        this.amount = amount;
        this.tendered = tendered;
        this.change = change;
        this.paymentNo = paymentNo;
        this.channelTradeNo = channelTradeNo;
        this.paidAt = paidAt;
    }

    public static Payment cash(
            Long saleId,
            String saleNo,
            Money amount,
            Money tendered,
            LocalDateTime paidAt
    ) {
        if (!tendered.isAtLeast(amount)) {
            throw new SaleDomainException("实收金额不足");
        }
        return new Payment(
                null,
                saleId,
                PaymentMethod.CASH,
                amount,
                tendered,
                tendered.subtract(amount),
                "CASH-" + saleNo,
                null,
                paidAt
        );
    }

    public static Payment completed(
            Long saleId,
            PaymentMethod method,
            Money amount,
            Money tendered,
            Money change,
            String paymentNo,
            String channelTradeNo,
            LocalDateTime paidAt
    ) {
        if (tendered.compareTo(amount) < 0) {
            throw new SaleDomainException("实收金额不能小于应付金额");
        }
        Money expectedChange = tendered.subtract(amount);
        if (change.compareTo(expectedChange) != 0) {
            throw new SaleDomainException("找零金额计算不正确");
        }
        if (method != PaymentMethod.CASH && (channelTradeNo == null || channelTradeNo.isBlank())) {
            throw new SaleDomainException("移动支付必须记录第三方支付订单号");
        }
        if (method != PaymentMethod.CASH
                && (tendered.compareTo(amount) != 0 || change.compareTo(Money.zero()) != 0)) {
            throw new SaleDomainException("移动支付实收金额必须等于应付金额且不能找零");
        }
        return new Payment(
                null,
                saleId,
                method,
                amount,
                tendered,
                change,
                paymentNo,
                channelTradeNo,
                paidAt
        );
    }

    public static Payment restore(
            Long id,
            Long saleId,
            PaymentMethod method,
            Money amount,
            Money tendered,
            Money change,
            String paymentNo,
            String channelTradeNo,
            LocalDateTime paidAt
    ) {
        return new Payment(
                id,
                saleId,
                method,
                amount,
                tendered,
                change,
                paymentNo,
                channelTradeNo,
                paidAt
        );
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

    public PaymentMethod getMethod() {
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

    public String getPaymentNo() {
        return paymentNo;
    }

    public String getChannelTradeNo() {
        return channelTradeNo;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }
}
