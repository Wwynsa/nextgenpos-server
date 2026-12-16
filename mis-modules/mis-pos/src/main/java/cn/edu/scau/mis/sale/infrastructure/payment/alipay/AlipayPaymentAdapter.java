package cn.edu.scau.mis.sale.infrastructure.payment.alipay;

import cn.edu.scau.mis.sale.application.payment.PaymentAdapter;
import cn.edu.scau.mis.sale.application.payment.PaymentAttempt;
import cn.edu.scau.mis.sale.application.payment.PaymentCommand;
import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
@RequiredArgsConstructor
public class AlipayPaymentAdapter implements PaymentAdapter {

    private final AlipaySandboxGateway gateway;

    @Override
    public PaymentMethod method() {
        return PaymentMethod.ALIPAY;
    }

    @Override
    public PaymentAttempt start(PaymentCommand command) {
        AlipaySandboxGateway.AlipayTrade trade = gateway.startPagePay(
                command.saleNo(),
                command.payable().getAmount(),
                "NextGenPOS-" + command.saleNo()
        );
        return PaymentAttempt.pending(
                PaymentMethod.ALIPAY,
                command.saleNo(),
                command.payable(),
                null,
                trade.paymentUrl(),
                "请在浏览器中打开支付宝沙箱收银台，用沙箱买家账号付款；完成后点击“已完成支付”"
        );
    }

    @Override
    public PaymentAttempt confirm(PaymentCommand command) {
        AlipaySandboxGateway.AlipayTrade trade = gateway.query(command.saleNo());
        if (!trade.paid()) {
            throw new SaleDomainException(409, "支付宝订单尚未支付，请稍后重试");
        }
        if (trade.tradeNo() == null || trade.tradeNo().isBlank()) {
            throw new SaleDomainException(409, "支付宝尚未返回交易订单号");
        }
        LocalDateTime paidAt = trade.paidAt() == null ? LocalDateTime.now() : trade.paidAt();
        return PaymentAttempt.succeeded(
                PaymentMethod.ALIPAY,
                command.saleNo(),
                trade.tradeNo(),
                command.payable(),
                command.payable(),
                cn.edu.scau.mis.sale.domain.money.Money.zero(),
                paidAt
        );
    }
}
