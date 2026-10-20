package cn.edu.scau.mis.service.impl;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.dto.ProductDTO;
import cn.edu.scau.mis.dto.ProductQuery;
import cn.edu.scau.mis.dto.ProductVO;
import cn.edu.scau.mis.entity.Category;
import cn.edu.scau.mis.entity.Product;
import cn.edu.scau.mis.mapper.CategoryMapper;
import cn.edu.scau.mis.mapper.ProductMapper;
import cn.edu.scau.mis.service.ProductService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private static final int MAX_PAGE_SIZE = 100;

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public Long create(ProductDTO dto) {
        Category category = categoryMapper.selectById(dto.getCategoryId());
        if (category == null) {
            throw new BusinessException(400, "分类不存在: " + dto.getCategoryId());
        }
        if (findByItemId(dto.getItemId()) != null) {
            throw new BusinessException(400, "商品编码已存在: " + dto.getItemId());
        }
        Product product = new Product();
        product.setCategoryId(dto.getCategoryId());
        product.setItemId(dto.getItemId());
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setMainImageUrl(dto.getMainImageUrl());
        product.setPrice(dto.getPrice());
        product.setStock(dto.getStock());
        product.setUnit(dto.getUnit());
        product.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        productMapper.insert(product);
        return product.getId();
    }

    @Override
    public void update(Long id, ProductDTO dto) {
        Product exist = productMapper.selectById(id);
        if (exist == null) {
            throw new BusinessException(404, "商品不存在: " + id);
        }
        if (categoryMapper.selectById(dto.getCategoryId()) == null) {
            throw new BusinessException(400, "分类不存在: " + dto.getCategoryId());
        }
        Product byItemId = findByItemId(dto.getItemId());
        if (byItemId != null && !byItemId.getId().equals(id)) {
            throw new BusinessException(400, "商品编码已被占用: " + dto.getItemId());
        }
        Product product = new Product();
        product.setId(id);
        product.setCategoryId(dto.getCategoryId());
        product.setItemId(dto.getItemId());
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setMainImageUrl(dto.getMainImageUrl());
        product.setPrice(dto.getPrice());
        product.setStock(dto.getStock());
        product.setUnit(dto.getUnit());
        product.setStatus(dto.getStatus());
        productMapper.updateById(product);
    }

    @Override
    public void delete(Long id) {
        if (productMapper.selectById(id) == null) {
            throw new BusinessException(404, "商品不存在: " + id);
        }
        productMapper.deleteById(id);
    }

    @Override
    public ProductVO getById(Long id) {
        Product product = productMapper.selectById(id);
        if (product == null) {
            throw new BusinessException(404, "商品不存在: " + id);
        }
        Category category = categoryMapper.selectById(product.getCategoryId());
        return toVO(product, category == null ? null : category.getName());
    }

    @Override
    public Page<ProductVO> page(ProductQuery query) {
        long pageNum = normalizePageNum(query.getPageNum());
        long pageSize = normalizePageSize(query.getPageSize());

        LambdaQueryWrapper<Product> wrapper = Wrappers.lambdaQuery(Product.class)
                .eq(query.getCategoryId() != null, Product::getCategoryId, query.getCategoryId())
                .eq(StringUtils.hasText(query.getItemId()), Product::getItemId, query.getItemId())
                .like(StringUtils.hasText(query.getName()), Product::getName, query.getName())
                .eq(query.getStatus() != null, Product::getStatus, query.getStatus())
                .orderByDesc(Product::getId);

        Page<Product> productPage = productMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
        Map<Long, String> categoryNames = loadCategoryNames();
        List<ProductVO> records = productPage.getRecords().stream()
                .map(product -> toVO(product, categoryNames.get(product.getCategoryId())))
                .toList();

        Page<ProductVO> result = new Page<>(productPage.getCurrent(), productPage.getSize(),
                productPage.getTotal());
        result.setRecords(records);
        return result;
    }

    private Product findByItemId(String itemId) {
        LambdaQueryWrapper<Product> wrapper = Wrappers.lambdaQuery(Product.class)
                .eq(Product::getItemId, itemId);
        return productMapper.selectOne(wrapper);
    }

    private Map<Long, String> loadCategoryNames() {
        Map<Long, String> categoryNames = new HashMap<>();
        categoryMapper.selectList(null, null, null)
                .forEach(category -> categoryNames.put(category.getId(), category.getName()));
        return categoryNames;
    }

    private ProductVO toVO(Product product, String categoryName) {
        ProductVO vo = new ProductVO();
        BeanUtils.copyProperties(product, vo);
        vo.setCategoryName(categoryName);
        return vo;
    }

    private long normalizePageNum(Integer pageNum) {
        return pageNum == null || pageNum < 1 ? 1 : pageNum;
    }

    private long normalizePageSize(Integer pageSize) {
        if (pageSize == null || pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }
}
