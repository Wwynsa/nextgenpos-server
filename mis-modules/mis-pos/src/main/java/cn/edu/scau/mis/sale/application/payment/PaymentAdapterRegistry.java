package cn.edu.scau.mis.sale.application.payment;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 通过适配器自身的 method() 完成注册，应用层不需要 switch/if 判断支付类型。
 */
@Component
public class PaymentAdapterRegistry {

    private final Map<PaymentMethod, PaymentAdapter> adapters;

    public PaymentAdapterRegistry(List<PaymentAdapter> paymentAdapters) {
        Map<PaymentMethod, PaymentAdapter> registered = new EnumMap<>(PaymentMethod.class);
        for (PaymentAdapter adapter : paymentAdapters) {
            PaymentAdapter previous = registered.put(adapter.method(), adapter);
            if (previous != null) {
                throw new IllegalStateException("支付适配器重复注册: " + adapter.method());
            }
        }
        this.adapters = Map.copyOf(registered);
    }

    public PaymentAttempt start(PaymentCommand command) {
        return requireAdapter(command.method()).start(command);
    }

    public PaymentAttempt confirm(PaymentCommand command) {
        return requireAdapter(command.method()).confirm(command);
    }

    private PaymentAdapter requireAdapter(PaymentMethod method) {
        if (method == null) {
            throw new SaleDomainException("支付方式不能为空");
        }
        PaymentAdapter adapter = adapters.get(method);
        if (adapter == null) {
            throw new SaleDomainException(400, "不支持的支付方式: " + method);
        }
        return adapter;
    }
}
