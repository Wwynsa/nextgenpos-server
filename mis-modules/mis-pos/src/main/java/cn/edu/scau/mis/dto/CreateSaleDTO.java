package cn.edu.scau.mis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Schema(description = "现金收银请求")
public class CreateSaleDTO {

    @Schema(description = "购物清单，不可为空")
    @NotEmpty(message = "购物清单不能为空")
    @Size(max = 100, message = "单次结算商品行不能超过100条")
    @Valid
    private List<CreateSaleItemDTO> items;

    @Schema(description = "实收现金（元）", example = "100.00")
    @NotNull(message = "实收金额不能为空")
    @DecimalMin(value = "0.00", message = "实收金额不能为负数")
    @Digits(integer = 8, fraction = 2, message = "实收金额最多8位整数和2位小数")
    private BigDecimal cashTendered;
}
