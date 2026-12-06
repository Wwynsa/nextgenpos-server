package cn.edu.scau.mis.mapper;

import cn.edu.scau.mis.entity.Product;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ProductMapper extends BaseMapper<Product> {

    /**
     * 原子扣减库存。条件更新可避免并发超卖，调用方必须检查影响行数。
     */
    @Update("""
            UPDATE product
            SET stock = stock - #{quantity}
            WHERE id = #{productId}
              AND stock >= #{quantity}
            """)
    int deductStock(@Param("productId") Long productId, @Param("quantity") int quantity);

    @Update("""
            UPDATE product
            SET stock = stock + #{quantity}
            WHERE id = #{productId}
            """)
    int increaseStock(@Param("productId") Long productId, @Param("quantity") int quantity);
}
