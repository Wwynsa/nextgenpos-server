package cn.edu.scau.mis.service;

import cn.edu.scau.mis.dto.ProductDTO;
import cn.edu.scau.mis.dto.ProductQuery;
import cn.edu.scau.mis.dto.ProductVO;

import java.util.List;

public interface ProductService {

    Long create(ProductDTO dto);

    void update(Long id, ProductDTO dto);

    void delete(Long id);

    ProductVO getById(Long id);

    List<ProductVO> list(ProductQuery query);

    int count(ProductQuery query);
}