package cn.edu.scau.mis.sale.interfaces.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

@Schema(description = "现金支付请求")
public record MakePaymentRequest(
        @Schema(description = "实收现金（元）", example = "100.00")
        @NotNull(message = "实收金额不能为空")
        @DecimalMin(value = "0.00", message = "实收金额不能为负数")
        @Digits(integer = 8, fraction = 2, message = "实收金额最多8位整数和2位小数")
        BigDecimal cashTendered
) {
}
