package cn.edu.scau.mis.sale.domain.repository;

import cn.edu.scau.mis.sale.domain.sale.SaleStatus;

public record UnpaidSaleQuery(
        SaleStatus status,
        String keyword,
        long pageNum,
        long pageSize
) {
    private static final long MAX_PAGE_SIZE = 100;

    public UnpaidSaleQuery {
        if (status == SaleStatus.PAID) {
            throw new IllegalArgumentException("未支付订单不能按 PAID 筛选");
        }
        keyword = keyword == null ? null : keyword.trim();
        pageNum = Math.max(pageNum, 1);
        pageSize = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);
    }
}
