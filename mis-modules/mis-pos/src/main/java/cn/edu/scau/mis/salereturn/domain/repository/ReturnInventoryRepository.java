package cn.edu.scau.mis.salereturn.domain.repository;

public interface ReturnInventoryRepository {

    boolean increaseStock(Long productId, int quantity);
}
