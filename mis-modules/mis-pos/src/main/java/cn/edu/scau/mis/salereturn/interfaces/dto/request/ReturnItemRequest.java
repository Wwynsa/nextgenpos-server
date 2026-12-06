package cn.edu.scau.mis.salereturn.interfaces.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReturnItemRequest(
        @NotNull(message = "原销售明细ID不能为空")
        Long saleItemId,

        @NotNull(message = "退货数量不能为空")
        @Min(value = 1, message = "退货数量必须为正整数")
        Integer quantity
) {
}
