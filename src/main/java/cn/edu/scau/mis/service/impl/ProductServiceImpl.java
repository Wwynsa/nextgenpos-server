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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductMapper productMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public Long create(ProductDTO dto) {
        Category category = categoryMapper.selectById(dto.getCategoryId());
        if (category == null) {
            throw new BusinessException(400, "分类不存在: " + dto.getCategoryId());
        }
        if (productMapper.selectByItemId(dto.getItemId()) != null) {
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
        Product byItemId = productMapper.selectByItemId(dto.getItemId());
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
        ProductVO vo = productMapper.selectVOById(id);
        if (vo == null) {
            throw new BusinessException(404, "商品不存在: " + id);
        }
        return vo;
    }

    @Override
    public List<ProductVO> list(ProductQuery query) {
        return productMapper.selectVOList(query);
    }

    @Override
    public int count(ProductQuery query) {
        return productMapper.countByQuery(query);
    }
}