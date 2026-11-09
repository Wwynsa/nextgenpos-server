package cn.edu.scau.mis.sale.application.result;

import cn.edu.scau.mis.sale.domain.sale.Payment;
import cn.edu.scau.mis.sale.domain.sale.Sale;

import java.util.Optional;

public record SaleDetail(Sale sale, Payment payment) {

    public Optional<Payment> optionalPayment() {
        return Optional.ofNullable(payment);
    }
}
