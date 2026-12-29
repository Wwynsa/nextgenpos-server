package cn.edu.scau.mis.service.impl;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.dto.CategoryDTO;
import cn.edu.scau.mis.entity.Category;
import cn.edu.scau.mis.mapper.CategoryMapper;
import cn.edu.scau.mis.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryMapper categoryMapper;

    @Override
    @CacheEvict(cacheNames = "categoryList", allEntries = true)
    public Long create(CategoryDTO dto) {
        if (categoryMapper.selectByCode(dto.getCode()) != null) {
            throw new BusinessException(400, "分类编码已存在: " + dto.getCode());
        }
        Category category = new Category();
        category.setCode(dto.getCode());
        category.setName(dto.getName());
        category.setDescription(dto.getDescription());
        category.setSortOrder(dto.getSortOrder() == null ? 0 : dto.getSortOrder());
        category.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        categoryMapper.insert(category);
        return category.getId();
    }

    @Override
    @CacheEvict(cacheNames = "categoryList", allEntries = true)
    public void update(Long id, CategoryDTO dto) {
        Category exist = categoryMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(404, "分类不存在: " + id);
        }
        Category byCode = categoryMapper.selectByCode(dto.getCode());
        if (byCode != null && !byCode.getId().equals(id)) {
            throw new BusinessException(400, "分类编码已被占用: " + dto.getCode());
        }
        Category category = new Category();
        category.setId(id);
        category.setCode(dto.getCode());
        category.setName(dto.getName());
        category.setDescription(dto.getDescription());
        category.setSortOrder(dto.getSortOrder());
        category.setStatus(dto.getStatus());
        categoryMapper.updateById(category);
    }

    @Override
    @CacheEvict(cacheNames = "categoryList", allEntries = true)
    public void delete(Long id) {
        if (categoryMapper.selectById(id) == null) {
            throw new BusinessException(404, "分类不存在: " + id);
        }
        int count = categoryMapper.countProductsByCategoryId(id);
        if (count > 0) {
            throw new BusinessException(400, "该分类下存在商品，无法删除");
        }
        categoryMapper.deleteById(id);
    }

    @Override
    public Category getById(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(404, "分类不存在: " + id);
        }
        return category;
    }

    @Override
    @Cacheable(cacheNames = "categoryList")
    public List<Category> list(String code, String name, Integer status) {
        return categoryMapper.selectList(code, name, status);
    }
}
