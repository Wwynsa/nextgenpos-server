package cn.edu.scau.mis.sale.infrastructure.persistence.assembler;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import cn.edu.scau.mis.sale.domain.pricing.PricingResult;
import cn.edu.scau.mis.sale.domain.sale.Payment;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.sale.domain.sale.SaleStatus;
import cn.edu.scau.mis.sale.infrastructure.persistence.po.PaymentPO;
import cn.edu.scau.mis.sale.infrastructure.persistence.po.SaleItemPO;
import cn.edu.scau.mis.sale.infrastructure.persistence.po.SalePO;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SalePersistenceAssembler {

    public SalePO toPO(Sale sale) {
        SalePO po = new SalePO();
        po.setId(sale.getId());
        po.setSaleNo(sale.getSaleNo());
        po.setOriginalAmount(sale.getOriginalTotal().getAmount());
        po.setTotalAmount(sale.getTotal().getAmount());
        po.setPricingStrategyCode(sale.getPricing().strategyCode());
        po.setPricingStrategyName(sale.getPricing().strategyName());
        po.setDiscountAmount(sale.getPricing().discountAmount().getAmount());
        po.setDiscountedAmount(sale.getPricing().finalAmount().getAmount());
        po.setFinalAmount(sale.getStatus() == SaleStatus.PAID
                ? sale.getFinalPaymentAmount().getAmount()
                : null);
        po.setStatus(sale.getStatus().name());
        po.setCreatedAt(sale.getCreatedAt());
        return po;
    }

    public SaleItemPO toPO(Long saleId, SaleItem item) {
        SaleItemPO po = new SaleItemPO();
        po.setId(item.getId());
        po.setSaleId(saleId);
        po.setProductId(item.getProductId());
        po.setProductName(item.getProductName());
        po.setPrice(item.getPrice().getAmount());
        po.setQuantity(item.getQuantity());
        po.setReturnedQuantity(item.getReturnedQuantity());
        po.setSubtotal(item.getSubtotal().getAmount());
        return po;
    }

    public PaymentPO toPO(Payment payment) {
        PaymentPO po = new PaymentPO();
        po.setId(payment.getId());
        po.setSaleId(payment.getSaleId());
        po.setMethod(payment.getMethod().name());
        po.setPaymentNo(payment.getPaymentNo());
        po.setChannelTradeNo(payment.getChannelTradeNo());
        po.setAmount(payment.getAmount().getAmount());
        po.setTendered(payment.getTendered().getAmount());
        po.setChangeAmount(payment.getChange().getAmount());
        po.setCreatedAt(payment.getPaidAt());
        return po;
    }

    public Sale toDomain(SalePO po, List<SaleItemPO> itemPOs) {
        List<SaleItem> items = itemPOs.stream().map(this::toDomain).toList();
        return Sale.restore(
                po.getId(),
                po.getSaleNo(),
                items,
                Money.yuan(po.getOriginalAmount()),
                Money.yuan(po.getTotalAmount()),
                new PricingResult(
                        po.getPricingStrategyCode(),
                        po.getPricingStrategyName(),
                        Money.yuan(po.getOriginalAmount()),
                        Money.yuan(po.getDiscountAmount()),
                        Money.yuan(po.getDiscountedAmount()),
                        po.getPricingStrategyCode() + " 定价快照"
                ),
                po.getFinalAmount() == null ? null : Money.yuan(po.getFinalAmount()),
                SaleStatus.valueOf(po.getStatus()),
                po.getCreatedAt()
        );
    }

    public SaleItem toDomain(SaleItemPO po) {
        return SaleItem.restore(
                po.getId(),
                po.getProductId(),
                po.getProductName(),
                Money.yuan(po.getPrice()),
                po.getQuantity(),
                po.getReturnedQuantity() == null ? 0 : po.getReturnedQuantity(),
                Money.yuan(po.getSubtotal())
        );
    }

    public Payment toDomain(PaymentPO po) {
        return Payment.restore(
                po.getId(),
                po.getSaleId(),
                PaymentMethod.valueOf(po.getMethod()),
                Money.yuan(po.getAmount()),
                Money.yuan(po.getTendered()),
                Money.yuan(po.getChangeAmount()),
                po.getPaymentNo(),
                po.getChannelTradeNo(),
                po.getCreatedAt()
        );
    }
}
