package cn.edu.scau.mis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
@Schema(description = "待结算商品明细")
public class CreateSaleItemDTO {

    @Schema(description = "商品 ID", example = "1")
    @NotNull(message = "商品ID不能为空")
    private Long productId;

    @Schema(description = "购买数量（正整数）", example = "2")
    @NotNull(message = "购买数量不能为空")
    @Min(value = 1, message = "购买数量必须为正整数")
    private Integer quantity;
}
