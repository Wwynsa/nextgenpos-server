package cn.edu.scau.mis.salereturn.domain;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.salereturn.domain.exception.ReturnDomainException;

public class SaleReturnItem {

    private Long id;
    private final Long saleItemId;
    private final Long productId;
    private final String productName;
    private final Money price;
    private final int quantity;
    private final Money refundSubtotal;

    private SaleReturnItem(
            Long id,
            Long saleItemId,
            Long productId,
            String productName,
            Money price,
            int quantity,
            Money refundSubtotal
    ) {
        if (saleItemId == null || productId == null) {
            throw new ReturnDomainException("退货明细必须关联原销售明细");
        }
        if (quantity <= 0) {
            throw new ReturnDomainException("退货数量必须为正整数");
        }
        this.id = id;
        this.saleItemId = saleItemId;
        this.productId = productId;
        this.productName = productName;
        this.price = price;
        this.quantity = quantity;
        this.refundSubtotal = refundSubtotal == null ? price.multiply(quantity) : refundSubtotal;
    }

    public static SaleReturnItem fromSaleItem(SaleItem saleItem, int quantity) {
        if (quantity <= 0) {
            throw new ReturnDomainException("退货数量必须为正整数");
        }
        if (quantity > saleItem.getReturnableQuantity()) {
            throw new ReturnDomainException(
                    saleItem.getProductName() + " 最多可退 " + saleItem.getReturnableQuantity()
            );
        }
        return new SaleReturnItem(
                null,
                saleItem.getId(),
                saleItem.getProductId(),
                saleItem.getProductName(),
                saleItem.getPrice(),
                quantity,
                null
        );
    }

    public static SaleReturnItem restore(
            Long id,
            Long saleItemId,
            Long productId,
            String productName,
            Money price,
            int quantity,
            Money refundSubtotal
    ) {
        return new SaleReturnItem(
                id,
                saleItemId,
                productId,
                productName,
                price,
                quantity,
                refundSubtotal
        );
    }

    public void assignPersistenceId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public Long getSaleItemId() {
        return saleItemId;
    }

    public Long getProductId() {
        return productId;
    }

    public String getProductName() {
        return productName;
    }

    public Money getPrice() {
        return price;
    }

    public int getQuantity() {
        return quantity;
    }

    public Money getRefundSubtotal() {
        return refundSubtotal;
    }
}
