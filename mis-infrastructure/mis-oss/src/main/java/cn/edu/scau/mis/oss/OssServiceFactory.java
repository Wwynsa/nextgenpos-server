package cn.edu.scau.mis.oss;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class OssServiceFactory {

    private final Map<String, OssService> services;
    private final String provider;

    public OssServiceFactory(List<OssService> ossServices,
                             @Value("${oss.provider:minio}") String provider) {
        if (!StringUtils.hasText(provider)) {
            throw new IllegalArgumentException("oss.provider 不能为空");
        }
        this.provider = provider;
        this.services = ossServices.stream()
                .collect(Collectors.toUnmodifiableMap(OssService::provider, Function.identity()));
    }

    public OssService current() {
        OssService service = services.get(provider);
        if (service == null) {
            throw new IllegalStateException("未找到 OSS 策略: " + provider);
        }
        return service;
    }
}
