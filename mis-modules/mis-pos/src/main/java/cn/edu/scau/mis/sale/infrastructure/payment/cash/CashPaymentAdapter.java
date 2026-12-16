package cn.edu.scau.mis.sale.infrastructure.payment.cash;

import cn.edu.scau.mis.sale.application.payment.PaymentAdapter;
import cn.edu.scau.mis.sale.application.payment.PaymentAttempt;
import cn.edu.scau.mis.sale.application.payment.PaymentCommand;
import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class CashPaymentAdapter implements PaymentAdapter {

    @Override
    public PaymentMethod method() {
        return PaymentMethod.CASH;
    }

    @Override
    public PaymentAttempt start(PaymentCommand command) {
        if (command.cashTendered() == null) {
            throw new SaleDomainException("实收金额不能为空");
        }
        if (!command.cashTendered().isAtLeast(command.payable())) {
            throw new SaleDomainException(
                    "实收金额不足：应付 " + command.payable().getAmount().toPlainString()
                            + " 元，实收 " + command.cashTendered().getAmount().toPlainString() + " 元"
            );
        }
        return PaymentAttempt.succeeded(
                PaymentMethod.CASH,
                "CASH-" + command.saleNo(),
                null,
                command.payable(),
                command.cashTendered(),
                command.cashTendered().subtract(command.payable()),
                LocalDateTime.now()
        );
    }

    @Override
    public PaymentAttempt confirm(PaymentCommand command) {
        return start(command);
    }
}
