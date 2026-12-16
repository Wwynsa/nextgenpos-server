package cn.edu.scau.mis.sale.application.payment;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;

import java.time.LocalDateTime;

public record PaymentAttempt(
        PaymentMethod method,
        PaymentAttemptStatus status,
        String paymentNo,
        String channelTradeNo,
        Money amount,
        Money tendered,
        Money change,
        String qrCode,
        String paymentUrl,
        LocalDateTime paidAt,
        String message
) {
    public static PaymentAttempt pending(
            PaymentMethod method,
            String paymentNo,
            Money amount,
            String qrCode,
            String paymentUrl,
            String message
    ) {
        return new PaymentAttempt(
                method,
                PaymentAttemptStatus.PENDING,
                paymentNo,
                null,
                amount,
                amount,
                Money.zero(),
                qrCode,
                paymentUrl,
                null,
                message
        );
    }

    public static PaymentAttempt succeeded(
            PaymentMethod method,
            String paymentNo,
            String channelTradeNo,
            Money amount,
            Money tendered,
            Money change,
            LocalDateTime paidAt
    ) {
        return new PaymentAttempt(
                method,
                PaymentAttemptStatus.SUCCEEDED,
                paymentNo,
                channelTradeNo,
                amount,
                tendered,
                change,
                null,
                null,
                paidAt,
                "支付成功"
        );
    }

    public boolean succeeded() {
        return status == PaymentAttemptStatus.SUCCEEDED;
    }
}
