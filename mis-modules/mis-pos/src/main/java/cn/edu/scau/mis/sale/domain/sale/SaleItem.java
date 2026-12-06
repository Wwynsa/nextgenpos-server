package cn.edu.scau.mis.sale.domain.sale;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.product.ProductSnapshot;

import java.util.Objects;

public class SaleItem {

    private Long id;
    private final Long productId;
    private final String productName;
    private final Money price;
    private int quantity;
    private final int returnedQuantity;
    private Money subtotal;

    private SaleItem(
            Long id,
            Long productId,
            String productName,
            Money price,
            int quantity,
            int returnedQuantity,
            Money subtotal
    ) {
        if (productId == null) {
            throw new SaleDomainException("商品ID不能为空");
        }
        if (productName == null || productName.isBlank()) {
            throw new SaleDomainException("商品名称不能为空");
        }
        if (price == null) {
            throw new SaleDomainException("商品单价不能为空");
        }
        if (quantity <= 0) {
            throw new SaleDomainException("购买数量必须为正整数");
        }
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.price = price;
        this.quantity = quantity;
        this.returnedQuantity = returnedQuantity;
        this.subtotal = subtotal == null ? calculateSubTotal() : subtotal;
    }

    public static SaleItem create(ProductSnapshot product, int quantity) {
        Objects.requireNonNull(product, "商品不能为空");
        return new SaleItem(
                null,
                product.productId(),
                product.productName(),
                product.price(),
                quantity,
                0,
                null
        );
    }

    public static SaleItem restore(
            Long id,
            Long productId,
            String productName,
            Money price,
            int quantity,
            Money subtotal
    ) {
        return restore(id, productId, productName, price, quantity, 0, subtotal);
    }

    public static SaleItem restore(
            Long id,
            Long productId,
            String productName,
            Money price,
            int quantity,
            int returnedQuantity,
            Money subtotal
    ) {
        return new SaleItem(
                id,
                productId,
                productName,
                price,
                quantity,
                returnedQuantity,
                subtotal
        );
    }

    public Money calculateSubTotal() {
        subtotal = price.multiply(quantity);
        return subtotal;
    }

    void increaseQuantity(int delta) {
        if (delta <= 0) {
            throw new SaleDomainException("增加数量必须为正整数");
        }
        quantity += delta;
        calculateSubTotal();
    }

    public void assignPersistenceId(Long id) {
        this.id = id;
    }

    public boolean sameProductAndPrice(Long otherProductId, Money otherPrice) {
        return productId.equals(otherProductId) && price.equals(otherPrice);
    }

    public Long getId() {
        return id;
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

    public int getReturnedQuantity() {
        return returnedQuantity;
    }

    public int getReturnableQuantity() {
        return quantity - returnedQuantity;
    }

    public Money getSubtotal() {
        return subtotal;
    }
}
