package cn.edu.scau.mis.salereturn.infrastructure.persistence.repository;

import cn.edu.scau.mis.salereturn.domain.SaleRefund;
import cn.edu.scau.mis.salereturn.domain.exception.ReturnDomainException;
import cn.edu.scau.mis.salereturn.domain.repository.SaleRefundRepository;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.assembler.SaleReturnPersistenceAssembler;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.mapper.SaleRefundMapper;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.po.SaleRefundPO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MybatisSaleRefundRepository implements SaleRefundRepository {

    private final SaleRefundMapper saleRefundMapper;
    private final SaleReturnPersistenceAssembler assembler;

    @Override
    public SaleRefund save(SaleRefund refund) {
        SaleRefundPO po = assembler.toPO(refund);
        if (saleRefundMapper.insert(po) != 1) {
            throw new ReturnDomainException(500, "退款记录保存失败");
        }
        refund.assignPersistenceId(po.getId());
        return refund;
    }
}
