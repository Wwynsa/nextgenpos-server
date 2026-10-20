package cn.edu.scau.mis;

import cn.edu.scau.mis.entity.Product;
import cn.edu.scau.mis.mapper.ProductMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class ProductMapperPageTest {

    @Autowired
    private ProductMapper productMapper;

    @Test
    void shouldPageProductsWithLambdaConditions() {
        LambdaQueryWrapper<Product> wrapper = Wrappers.lambdaQuery(Product.class)
                .eq(Product::getCategoryId, 1L)
                .eq(Product::getStatus, 1)
                .orderByDesc(Product::getId);

        Page<Product> result = productMapper.selectPage(new Page<>(1, 2), wrapper);

        assertEquals(4, result.getTotal());
        assertEquals(2, result.getRecords().size());
        assertEquals(2, result.getPages());
        assertTrue(result.getRecords().stream()
                .allMatch(product -> product.getCategoryId().equals(1L) && product.getStatus() == 1));
    }

    @Test
    void shouldReturnLaterPageAndExactItem() {
        Page<Product> lastPage = productMapper.selectPage(new Page<>(4, 5),
                Wrappers.lambdaQuery(Product.class).orderByDesc(Product::getId));
        assertEquals(17, lastPage.getTotal());
        assertEquals(2, lastPage.getRecords().size());
        assertFalse(lastPage.getRecords().isEmpty());

        Product product = productMapper.selectOne(Wrappers.lambdaQuery(Product.class)
                .eq(Product::getItemId, "2000000000015"));
        assertEquals("2000000000015", product.getItemId());
    }
}
