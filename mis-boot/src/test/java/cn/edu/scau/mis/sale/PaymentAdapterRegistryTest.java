package cn.edu.scau.mis.sale;

import cn.edu.scau.mis.sale.application.payment.PaymentAdapter;
import cn.edu.scau.mis.sale.application.payment.PaymentAdapterRegistry;
import cn.edu.scau.mis.sale.application.payment.PaymentAttempt;
import cn.edu.scau.mis.sale.application.payment.PaymentCommand;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PaymentAdapterRegistryTest {

    @Test
    void shouldRouteByAdapterMethodWithoutSwitchInCaller() {
        AtomicReference<PaymentMethod> called = new AtomicReference<>();
        PaymentAdapter alipay = new StubAdapter(PaymentMethod.ALIPAY, called);
        PaymentAdapter registryAdapter = new StubAdapter(PaymentMethod.WECHAT, called);
        PaymentAdapterRegistry registry =
                new PaymentAdapterRegistry(List.of(alipay, registryAdapter));
        PaymentCommand command = new PaymentCommand(
                1L,
                "S-1",
                Money.yuan(new BigDecimal("12.30")),
                PaymentMethod.ALIPAY,
                null
        );

        PaymentAttempt attempt = registry.start(command);

        assertEquals(PaymentMethod.ALIPAY, called.get());
        assertEquals("S-1-ALIPAY", attempt.paymentNo());
    }

    private static final class StubAdapter implements PaymentAdapter {
        private final PaymentMethod method;
        private final AtomicReference<PaymentMethod> called;

        private StubAdapter(PaymentMethod method, AtomicReference<PaymentMethod> called) {
            this.method = method;
            this.called = called;
        }

        @Override
        public PaymentMethod method() {
            return method;
        }

        @Override
        public PaymentAttempt start(PaymentCommand command) {
            called.set(method);
            return PaymentAttempt.pending(
                    method,
                    command.saleNo() + "-" + method.name(),
                    command.payable(),
                    "mock-qr",
                    "https://sandbox.example/pay",
                    "pending"
            );
        }

        @Override
        public PaymentAttempt confirm(PaymentCommand command) {
            called.set(method);
            return PaymentAttempt.succeeded(
                    method,
                    command.saleNo(),
                    "TRADE-" + method.name(),
                    command.payable(),
                    command.payable(),
                    Money.zero(),
                    LocalDateTime.now()
            );
        }
    }
}
