package cn.edu.scau.mis.salereturn.infrastructure.product;

import cn.edu.scau.mis.mapper.ProductMapper;
import cn.edu.scau.mis.salereturn.domain.repository.ReturnInventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MybatisReturnInventoryAdapter implements ReturnInventoryRepository {

    private final ProductMapper productMapper;

    @Override
    public boolean increaseStock(Long productId, int quantity) {
        return productMapper.increaseStock(productId, quantity) == 1;
    }
}
