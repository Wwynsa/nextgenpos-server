package cn.edu.scau.mis.sale.infrastructure.payment.alipay;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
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
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class AlipaySandboxGateway {

    private static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    private final AlipayProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public AlipayTrade startPagePay(String outTradeNo, BigDecimal amount, String subject) {
        if (isMock()) {
            return new AlipayTrade(
                    "WAIT_BUYER_PAY",
                    null,
                    null,
                    "https://sandbox.alipay.example/cashier?outTradeNo=" + outTradeNo,
                    null
            );
        }
        requireRealConfiguration();
        try {
            Map<String, Object> biz = new LinkedHashMap<>();
            biz.put("out_trade_no", outTradeNo);
            biz.put("product_code", "FAST_INSTANT_TRADE_PAY");
            biz.put("total_amount", amount.setScale(2).toPlainString());
            biz.put("subject", subject);
            biz.put("timeout_express", "15m");
            Map<String, String> params = signedParams("alipay.trade.page.pay", biz);
            String paymentUrl = properties.getGatewayUrl() + "?"
                    + params.entrySet().stream()
                    .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                    .collect(Collectors.joining("&"));
            return new AlipayTrade(
                    "WAIT_BUYER_PAY",
                    null,
                    null,
                    paymentUrl,
                    null
            );
        } catch (Exception exception) {
            throw new IllegalStateException("支付宝沙箱收银台链接生成失败: " + exception.getMessage(), exception);
        }
    }

    public AlipayTrade query(String outTradeNo) {
        if (isMock()) {
            LocalDateTime paidAt = LocalDateTime.now();
            return new AlipayTrade(
                    "TRADE_SUCCESS",
                    "2026ALI" + outTradeNo,
                    null,
                    null,
                    paidAt
            );
        }
        Map<String, Object> biz = Map.of("out_trade_no", outTradeNo);
        JsonNode response = invoke("alipay.trade.query", biz);
        String sendPayDate = text(response, "send_pay_date");
        return new AlipayTrade(
                requiredText(response, "trade_status"),
                text(response, "trade_no"),
                null,
                null,
                sendPayDate == null ? null : LocalDateTime.parse(sendPayDate, TIMESTAMP)
        );
    }

    private JsonNode invoke(String method, Map<String, Object> biz) {
        requireRealConfiguration();
        try {
            Map<String, String> params = signedParams(method, biz);

            String form = params.entrySet().stream()
                    .map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                    .collect(Collectors.joining("&"));
            HttpRequest request = HttpRequest.newBuilder(URI.create(properties.getGatewayUrl()))
                    .header("Content-Type", "application/x-www-form-urlencoded;charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<String> httpResponse =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (httpResponse.statusCode() != 200) {
                throw new IllegalStateException("支付宝网关 HTTP " + httpResponse.statusCode());
            }
            JsonNode root = objectMapper.readTree(httpResponse.body());
            String responseKey = method.replace('.', '_') + "_response";
            JsonNode response = root.path(responseKey);
            if (!"10000".equals(text(response, "code"))) {
                throw new IllegalStateException(
                        "支付宝调用失败: " + text(response, "sub_msg") + " / " + text(response, "msg")
                );
            }
            return response;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("支付宝请求被中断", exception);
        } catch (Exception exception) {
            throw new IllegalStateException("支付宝沙箱请求失败: " + exception.getMessage(), exception);
        }
    }

    private Map<String, String> signedParams(String method, Map<String, Object> biz) throws Exception {
        Map<String, String> params = new TreeMap<>();
        params.put("app_id", properties.getAppId());
        params.put("method", method);
        params.put("format", "JSON");
        params.put("charset", "utf-8");
        params.put("sign_type", "RSA2");
        params.put("timestamp", LocalDateTime.now(SHANGHAI).format(TIMESTAMP));
        params.put("version", "1.0");
        params.put("biz_content", objectMapper.writeValueAsString(biz));
        if (!properties.getNotifyUrl().isBlank()) {
            params.put("notify_url", properties.getNotifyUrl());
        }
        if ("alipay.trade.page.pay".equals(method) && !properties.getReturnUrl().isBlank()) {
            params.put("return_url", properties.getReturnUrl());
        }
        String canonical = params.entrySet().stream()
                .filter(entry -> entry.getValue() != null && !entry.getValue().isBlank())
                .map(entry -> entry.getKey() + "=" + entry.getValue())
                .collect(Collectors.joining("&"));
        params.put("sign", sign(canonical));
        return params;
    }

    private String sign(String content) throws Exception {
        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(loadPrivateKey());
        signer.update(content.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(signer.sign());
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
        byte[] keyBytes = Base64.getDecoder().decode(normalized);
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
    }

    private void requireRealConfiguration() {
        boolean hasPrivateKey = !properties.getMerchantPrivateKey().isBlank()
                || !properties.getMerchantPrivateKeyPath().isBlank();
        if (properties.getAppId().isBlank() || !hasPrivateKey) {
            throw new IllegalStateException(
                    "支付宝真实沙箱模式缺少 ALIPAY_APP_ID、"
                            + "ALIPAY_MERCHANT_PRIVATE_KEY 或 ALIPAY_MERCHANT_PRIVATE_KEY_PATH"
            );
        }
    }

    private boolean isMock() {
        return !"real".equalsIgnoreCase(properties.getMode());
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asText();
    }

    private String requiredText(JsonNode node, String field) {
        String value = text(node, field);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("支付宝响应缺少字段: " + field);
        }
        return value;
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    public record AlipayTrade(
            String tradeStatus,
            String tradeNo,
            String qrCode,
            String paymentUrl,
            LocalDateTime paidAt
    ) {
        public boolean paid() {
            return "TRADE_SUCCESS".equals(tradeStatus) || "TRADE_FINISHED".equals(tradeStatus);
        }
    }
}
