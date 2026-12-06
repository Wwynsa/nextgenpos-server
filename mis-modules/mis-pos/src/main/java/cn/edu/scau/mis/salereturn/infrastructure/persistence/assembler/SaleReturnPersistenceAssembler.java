package cn.edu.scau.mis.salereturn.infrastructure.persistence.assembler;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.salereturn.domain.ReturnableSaleSummary;
import cn.edu.scau.mis.salereturn.domain.SaleRefund;
import cn.edu.scau.mis.salereturn.domain.SaleReturn;
import cn.edu.scau.mis.salereturn.domain.SaleReturnItem;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.po.ReturnableSaleSummaryPO;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.po.SaleRefundPO;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.po.SaleReturnItemPO;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.po.SaleReturnPO;
import org.springframework.stereotype.Component;

@Component
public class SaleReturnPersistenceAssembler {

    public SaleReturnPO toPO(SaleReturn saleReturn) {
        SaleReturnPO po = new SaleReturnPO();
        po.setId(saleReturn.getId());
        po.setReturnNo(saleReturn.getReturnNo());
        po.setSaleId(saleReturn.getSaleId());
        po.setRefundAmount(saleReturn.getRefundAmount().getAmount());
        po.setReason(saleReturn.getReason());
        po.setCreatedAt(saleReturn.getCreatedAt());
        return po;
    }

    public SaleReturnItemPO toPO(Long returnId, SaleReturnItem item) {
        SaleReturnItemPO po = new SaleReturnItemPO();
        po.setId(item.getId());
        po.setReturnId(returnId);
        po.setSaleItemId(item.getSaleItemId());
        po.setProductId(item.getProductId());
        po.setProductName(item.getProductName());
        po.setPrice(item.getPrice().getAmount());
        po.setQuantity(item.getQuantity());
        po.setRefundSubtotal(item.getRefundSubtotal().getAmount());
        return po;
    }

    public SaleRefundPO toPO(SaleRefund refund) {
        SaleRefundPO po = new SaleRefundPO();
        po.setId(refund.getId());
        po.setReturnId(refund.getReturnId());
        po.setSaleId(refund.getSaleId());
        po.setMethod(refund.getMethod());
        po.setAmount(refund.getAmount().getAmount());
        po.setRefundedAt(refund.getRefundedAt());
        return po;
    }

    public ReturnableSaleSummary toDomain(ReturnableSaleSummaryPO po) {
        return new ReturnableSaleSummary(
                po.getSaleId(),
                po.getSaleNo(),
                Money.yuan(po.getTotalAmount()),
                po.getCreatedAt(),
                po.getReturnableQuantity() == null ? 0 : po.getReturnableQuantity()
        );
    }
}
