package cn.edu.scau.mis.sale.interfaces.dto.request;

import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@Schema(description = "移动支付请求")
public record MobilePaymentRequest(
        @Schema(description = "支付方式：WECHAT 或 ALIPAY", example = "ALIPAY")
        @NotNull(message = "支付方式不能为空")
        PaymentMethod method,

        @Schema(description = "优惠策略编码；创建支付订单时传入", example = "BEST_PRICE")
        String pricingStrategyCode
) {
}
