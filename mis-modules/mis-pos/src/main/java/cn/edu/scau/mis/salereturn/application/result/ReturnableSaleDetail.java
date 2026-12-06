package cn.edu.scau.mis.salereturn.application.result;

import cn.edu.scau.mis.sale.domain.sale.Sale;

import java.util.Map;

public record ReturnableSaleDetail(
        Sale sale,
        Map<Long, Integer> returnedQuantities
) {
}
