package cn.edu.scau.mis.service;

import cn.edu.scau.mis.dto.CategoryDTO;
import cn.edu.scau.mis.entity.Category;

import java.util.List;

public interface CategoryService {

    Long create(CategoryDTO dto);

    void update(Long id, CategoryDTO dto);

    void delete(Long id);

    Category getById(Long id);

    List<Category> list(String code, String name, Integer status);
}