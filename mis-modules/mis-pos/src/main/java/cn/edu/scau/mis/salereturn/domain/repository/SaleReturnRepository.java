package cn.edu.scau.mis.salereturn.domain.repository;

import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.salereturn.domain.ReturnableSaleSummary;
import cn.edu.scau.mis.salereturn.domain.SaleReturn;

import java.util.Map;

public interface SaleReturnRepository {

    boolean reserveReturnQuantity(Long saleId, Long saleItemId, int quantity);

    SaleReturn save(SaleReturn saleReturn);

    Map<Long, Integer> findReturnedQuantities(Long saleId);

    PageResult<ReturnableSaleSummary> findPaidSales(
            String keyword,
            long pageNum,
            long pageSize
    );
}
