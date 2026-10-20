package cn.edu.scau.mis.mapper;

import cn.edu.scau.mis.entity.Category;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CategoryMapper {

    int insert(Category category);

    int updateById(Category category);

    int deleteById(@Param("id") Long id);

    Category selectById(@Param("id") Long id);

    Category selectByCode(@Param("code") String code);

    List<Category> selectList(@Param("code") String code,
                              @Param("name") String name,
                              @Param("status") Integer status);

    int countProductsByCategoryId(@Param("categoryId") Long categoryId);
}