package cn.edu.scau.mis.mapper;

import cn.edu.scau.mis.dto.ProductQuery;
import cn.edu.scau.mis.dto.ProductVO;
import cn.edu.scau.mis.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductMapper {

    int insert(Product product);

    int updateById(Product product);

    int deleteById(@Param("id") Long id);

    Product selectById(@Param("id") Long id);

    Product selectByItemId(@Param("itemId") String itemId);

    ProductVO selectVOById(@Param("id") Long id);

    List<ProductVO> selectVOList(@Param("query") ProductQuery query);

    List<Product> selectByCategoryId(@Param("categoryId") Long categoryId);

    int countByQuery(@Param("query") ProductQuery query);
}