package cn.edu.scau.mis.service;

import cn.edu.scau.mis.dto.CreateSaleDTO;
import cn.edu.scau.mis.dto.SaleVO;

public interface SaleService {

    SaleVO createSale(CreateSaleDTO dto);

    SaleVO getById(Long id);
}
