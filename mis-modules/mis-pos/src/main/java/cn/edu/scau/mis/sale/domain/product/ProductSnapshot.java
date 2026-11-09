package cn.edu.scau.mis.sale.domain.product;

import cn.edu.scau.mis.sale.domain.money.Money;

public record ProductSnapshot(
        Long productId,
        String productName,
        Money price,
        Integer stock,
        Integer status
) {
    public boolean isAvailable() {
        return status != null && status == 1;
    }
}
