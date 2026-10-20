package cn.edu.scau.mis.service;

import cn.edu.scau.mis.dto.ProductDTO;
import cn.edu.scau.mis.dto.ProductQuery;
import cn.edu.scau.mis.dto.ProductVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

public interface ProductService {

    Long create(ProductDTO dto);

    void update(Long id, ProductDTO dto);

    void delete(Long id);

    ProductVO getById(Long id);

    Page<ProductVO> page(ProductQuery query);
}
