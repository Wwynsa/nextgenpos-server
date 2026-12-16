package cn.edu.scau.mis.sale.infrastructure.payment.wechat;

import cn.edu.scau.mis.sale.application.payment.PaymentAdapter;
import cn.edu.scau.mis.sale.application.payment.PaymentAttempt;
import cn.edu.scau.mis.sale.application.payment.PaymentCommand;
import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class WechatPaymentAdapter implements PaymentAdapter {

    private final WechatPayNativeGateway gateway;

    @Override
    public PaymentMethod method() {
        return PaymentMethod.WECHAT;
    }

    @Override
    public PaymentAttempt start(PaymentCommand command) {
        WechatPayNativeGateway.WechatTrade trade = gateway.start(
                command.saleNo(),
                command.payable().getAmount(),
                "NextGenPOS-" + command.saleNo()
        );
        return PaymentAttempt.pending(
                PaymentMethod.WECHAT,
                command.saleNo(),
                command.payable(),
                trade.codeUrl(),
                null,
                "请使用微信扫码；本机无可用微信沙箱时使用 mock 模式演示"
        );
    }

    @Override
    public PaymentAttempt confirm(PaymentCommand command) {
        WechatPayNativeGateway.WechatTrade trade = gateway.query(command.saleNo());
        if (!trade.paid()) {
            throw new SaleDomainException(409, "微信支付订单尚未支付，请稍后重试");
        }
        if (trade.transactionId() == null || trade.transactionId().isBlank()) {
            throw new SaleDomainException(409, "微信支付尚未返回交易订单号");
        }
        return PaymentAttempt.succeeded(
                PaymentMethod.WECHAT,
                command.saleNo(),
                trade.transactionId(),
                command.payable(),
                command.payable(),
                Money.zero(),
                trade.paidAt() == null ? LocalDateTime.now() : trade.paidAt()
        );
    }
}
