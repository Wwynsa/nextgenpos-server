package cn.edu.scau.mis.oss.minio;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "oss.minio")
public class MinioOssProperties {

    private String endpoint;
    private String publicUrl;
    private String accessKey;
    private String secretKey;
    private String bucket;
}
