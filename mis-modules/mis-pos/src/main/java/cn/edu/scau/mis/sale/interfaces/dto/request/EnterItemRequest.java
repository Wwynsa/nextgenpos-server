package cn.edu.scau.mis.sale.interfaces.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "加入销售明细")
public record EnterItemRequest(
        @Schema(description = "商品 ID", example = "1")
        @NotNull(message = "商品ID不能为空")
        Long productId,

        @Schema(description = "购买数量", example = "2")
        @NotNull(message = "购买数量不能为空")
        @Min(value = 1, message = "购买数量必须为正整数")
        Integer quantity
) {
}
