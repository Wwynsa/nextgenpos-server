package cn.edu.scau.mis.sale.domain.product;

public interface InventoryRepository {

    boolean deductStock(Long productId, int quantity);
}
