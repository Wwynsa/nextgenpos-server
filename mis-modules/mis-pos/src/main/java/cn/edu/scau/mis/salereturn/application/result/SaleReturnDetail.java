package cn.edu.scau.mis.salereturn.application.result;

import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.salereturn.domain.SaleRefund;
import cn.edu.scau.mis.salereturn.domain.SaleReturn;

public record SaleReturnDetail(
        Sale sale,
        SaleReturn saleReturn,
        SaleRefund refund
) {
}
