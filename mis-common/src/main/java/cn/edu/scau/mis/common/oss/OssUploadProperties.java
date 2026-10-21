package cn.edu.scau.mis.common.oss;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "oss.upload")
public class OssUploadProperties {

    private long maxImageSizeBytes = 5 * 1024 * 1024;
    private String productDirectory = "products";
}
