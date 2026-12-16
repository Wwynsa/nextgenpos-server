package cn.edu.scau.mis.sale.infrastructure.payment.wechat;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "payment.wechat")
public class WechatPayProperties {

    private String mode = "mock";
    private String apiBaseUrl = "https://api.mch.weixin.qq.com";
    private String appId = "";
    private String merchantId = "";
    private String merchantSerialNo = "";
    private String merchantPrivateKey = "";
    private String merchantPrivateKeyPath = "";
    private String notifyUrl = "";
}
