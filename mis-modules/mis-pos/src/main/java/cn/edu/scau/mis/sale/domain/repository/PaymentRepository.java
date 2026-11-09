package cn.edu.scau.mis.sale.domain.repository;

import cn.edu.scau.mis.sale.domain.sale.Payment;

import java.util.Optional;

public interface PaymentRepository {

    Payment save(Payment payment);

    Optional<Payment> findBySaleId(Long saleId);
}
