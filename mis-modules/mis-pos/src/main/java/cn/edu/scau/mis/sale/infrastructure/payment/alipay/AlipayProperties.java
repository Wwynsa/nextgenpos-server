package cn.edu.scau.mis.sale.infrastructure.payment.alipay;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "payment.alipay")
public class AlipayProperties {

    private String mode = "mock";
    private String gatewayUrl = "https://openapi-sandbox.dl.alipaydev.com/gateway.do";
    private String appId = "";
    private String merchantPrivateKey = "";
    private String merchantPrivateKeyPath = "";
    private String notifyUrl = "";
    private String returnUrl = "http://localhost:5173/sale/checkout";
}
