package cn.edu.scau.mis.sale.infrastructure.persistence.repository;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.repository.PaymentRepository;
import cn.edu.scau.mis.sale.domain.sale.Payment;
import cn.edu.scau.mis.sale.infrastructure.persistence.assembler.SalePersistenceAssembler;
import cn.edu.scau.mis.sale.infrastructure.persistence.mapper.PaymentMapper;
import cn.edu.scau.mis.sale.infrastructure.persistence.po.PaymentPO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class MybatisPaymentRepository implements PaymentRepository {

    private final PaymentMapper paymentMapper;
    private final SalePersistenceAssembler assembler;

    @Override
    public Payment save(Payment payment) {
        PaymentPO po = assembler.toPO(payment);
        if (paymentMapper.insert(po) != 1) {
            throw new SaleDomainException(500, "支付记录保存失败");
        }
        payment.assignPersistenceId(po.getId());
        return payment;
    }

    @Override
    public Optional<Payment> findBySaleId(Long saleId) {
        PaymentPO po = paymentMapper.selectOne(
                Wrappers.lambdaQuery(PaymentPO.class).eq(PaymentPO::getSaleId, saleId)
        );
        return po == null ? Optional.empty() : Optional.of(assembler.toDomain(po));
    }
}
