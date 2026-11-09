package cn.edu.scau.mis.sale.infrastructure.product;

import cn.edu.scau.mis.entity.Product;
import cn.edu.scau.mis.mapper.ProductMapper;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.product.InventoryRepository;
import cn.edu.scau.mis.sale.domain.product.ProductCatalogRepository;
import cn.edu.scau.mis.sale.domain.product.ProductSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class MybatisProductAdapter implements ProductCatalogRepository, InventoryRepository {

    private final ProductMapper productMapper;

    @Override
    public Optional<ProductSnapshot> findById(Long productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            return Optional.empty();
        }
        return Optional.of(new ProductSnapshot(
                product.getId(),
                product.getName(),
                Money.yuan(product.getPrice()),
                product.getStock(),
                product.getStatus()
        ));
    }

    @Override
    public boolean deductStock(Long productId, int quantity) {
        return productMapper.deductStock(productId, quantity) == 1;
    }
}
