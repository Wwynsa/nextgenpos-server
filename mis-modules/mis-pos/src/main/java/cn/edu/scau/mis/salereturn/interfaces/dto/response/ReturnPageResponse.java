package cn.edu.scau.mis.salereturn.interfaces.dto.response;

import java.util.List;

public record ReturnPageResponse<T>(
        List<T> list,
        long total,
        long pageNum,
        long pageSize
) {
}
