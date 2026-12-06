package cn.edu.scau.mis.salereturn.interfaces.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateSaleReturnRequest(
        @NotNull(message = "原销售单ID不能为空")
        Long saleId,

        @NotBlank(message = "退货原因不能为空")
        @Size(max = 500, message = "退货原因不能超过500字")
        String reason,

        @NotEmpty(message = "退货明细不能为空")
        List<@Valid ReturnItemRequest> items
) {
}
