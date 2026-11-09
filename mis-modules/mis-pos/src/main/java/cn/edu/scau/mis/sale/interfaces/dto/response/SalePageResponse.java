package cn.edu.scau.mis.sale.interfaces.dto.response;

import java.util.List;

public record SalePageResponse<T>(
        List<T> list,
        long total,
        long pageNum,
        long pageSize
) {
}
