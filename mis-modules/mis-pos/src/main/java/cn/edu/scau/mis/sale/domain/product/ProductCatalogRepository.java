package cn.edu.scau.mis.sale.domain.product;

import java.util.Optional;

public interface ProductCatalogRepository {

    Optional<ProductSnapshot> findById(Long productId);
}
