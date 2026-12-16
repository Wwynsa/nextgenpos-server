package cn.edu.scau.mis.sale.interfaces.dto.request;

import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import java.math.BigDecimal;

@Schema(description = "收款请求；method 省略时兼容旧客户端按现金处理")
public record MakePaymentRequest(
        @Schema(description = "支付方式：CASH/WECHAT/ALIPAY", example = "CASH")
        PaymentMethod method,

        @Schema(description = "实收现金（元）", example = "100.00")
        @DecimalMin(value = "0.00", message = "实收金额不能为负数")
        @Digits(integer = 8, fraction = 2, message = "实收金额最多8位整数和2位小数")
        BigDecimal cashTendered,

        @Schema(description = "选择的优惠策略编码；省略时按原价", example = "BEST_PRICE")
        String pricingStrategyCode
) {
}
