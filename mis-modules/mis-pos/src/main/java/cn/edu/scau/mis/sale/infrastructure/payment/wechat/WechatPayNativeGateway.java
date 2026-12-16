package cn.edu.scau.mis.sale.infrastructure.payment.wechat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class WechatPayNativeGateway {

    private final WechatPayProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public WechatTrade start(String outTradeNo, BigDecimal amount, String description) {
        if (isMock()) {
            return new WechatTrade(
                    "NOTPAY",
                    null,
                    "weixin://wxpay/bizpayurl?pr=" + outTradeNo,
                    null
            );
        }
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("appid", properties.getAppId());
            body.put("mchid", properties.getMerchantId());
            body.put("description", description);
            body.put("out_trade_no", outTradeNo);
            body.put("notify_url", properties.getNotifyUrl());
            body.put("amount", Map.of(
                    "total", amount.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).intValueExact(),
                    "currency", "CNY"
            ));
            JsonNode response = invoke("POST", "/v3/pay/transactions/native",
                    objectMapper.writeValueAsString(body));
            return new WechatTrade(
                    "NOTPAY",
                    null,
                    requiredText(response, "code_url"),
                    null
            );
        } catch (Exception exception) {
            throw wrap(exception);
        }
    }

    public WechatTrade query(String outTradeNo) {
        if (isMock()) {
            return new WechatTrade(
                    "SUCCESS",
                    "420000" + outTradeNo,
                    null,
                    LocalDateTime.now()
            );
        }
        try {
            String path = "/v3/pay/transactions/out-trade-no/"
                    + encode(outTradeNo)
                    + "?mchid=" + encode(properties.getMerchantId());
            JsonNode response = invoke("GET", path, "");
            String successTime = text(response, "success_time");
            return new WechatTrade(
                    requiredText(response, "trade_state"),
                    text(response, "transaction_id"),
                    null,
                    successTime == null
                            ? null
                            : OffsetDateTime.parse(successTime)
                                    .atZoneSameInstant(ZoneId.of("Asia/Shanghai"))
                                    .toLocalDateTime()
            );
        } catch (Exception exception) {
            throw wrap(exception);
        }
    }

    private JsonNode invoke(String method, String pathWithQuery, String body) throws Exception {
        requireRealConfiguration();
        String url = properties.getApiBaseUrl() + pathWithQuery;
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .header("Accept", "application/json")
                .header("Authorization", authorization(method, pathWithQuery, body));
        if ("POST".equals(method)) {
            builder.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        } else {
            builder.GET();
        }
        HttpResponse<String> response =
                httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalStateException(
                    "微信支付 HTTP " + response.statusCode() + ": " + response.body()
            );
        }
        return objectMapper.readTree(response.body());
    }

    private String authorization(String method, String pathWithQuery, String body) throws Exception {
        String timestamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonce = UUID.randomUUID().toString().replace("-", "");
        String message = method + "\n" + pathWithQuery + "\n" + timestamp + "\n" + nonce + "\n" + body + "\n";
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(loadPrivateKey());
        signer.update(message.getBytes(StandardCharsets.UTF_8));
        String signature = Base64.getEncoder().encodeToString(signer.sign());
        return "WECHATPAY2-SHA256-RSA2048 "
                + "mchid=\"" + properties.getMerchantId() + "\","
                + "nonce_str=\"" + nonce + "\","
                + "signature=\"" + signature + "\","
                + "timestamp=\"" + timestamp + "\","
                + "serial_no=\"" + properties.getMerchantSerialNo() + "\"";
    }

    private PrivateKey loadPrivateKey() throws Exception {
        String pem = properties.getMerchantPrivateKey();
        if ((pem == null || pem.isBlank()) && !properties.getMerchantPrivateKeyPath().isBlank()) {
            pem = Files.readString(Path.of(properties.getMerchantPrivateKeyPath()));
        }
        String normalized = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");
        return KeyFactory.getInstance("RSA").generatePrivate(
                new PKCS8EncodedKeySpec(Base64.getDecoder().decode(normalized))
        );
    }

    private void requireRealConfiguration() {
        boolean hasPrivateKey = !properties.getMerchantPrivateKey().isBlank()
                || !properties.getMerchantPrivateKeyPath().isBlank();
        if (properties.getAppId().isBlank()
                || properties.getMerchantId().isBlank()
                || properties.getMerchantSerialNo().isBlank()
                || !hasPrivateKey
                || properties.getNotifyUrl().isBlank()) {
            throw new IllegalStateException("微信支付真实模式缺少商户号、证书序列号、私钥或回调地址");
        }
    }

    private boolean isMock() {
        return !"real".equalsIgnoreCase(properties.getMode());
    }

    private IllegalStateException wrap(Exception exception) {
        return new IllegalStateException("微信支付请求失败: " + exception.getMessage(), exception);
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private String requiredText(JsonNode node, String field) {
        String value = text(node, field);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("微信支付响应缺少字段: " + field);
        }
        return value;
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public record WechatTrade(
            String tradeState,
            String transactionId,
            String codeUrl,
            LocalDateTime paidAt
    ) {
        public boolean paid() {
            return "SUCCESS".equals(tradeState);
        }
    }
}
