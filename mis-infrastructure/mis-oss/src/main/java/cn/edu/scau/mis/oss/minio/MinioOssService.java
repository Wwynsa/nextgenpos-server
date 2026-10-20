package cn.edu.scau.mis.oss.minio;

import cn.edu.scau.mis.oss.OssException;
import cn.edu.scau.mis.oss.OssService;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.InputStream;

@Service
@RequiredArgsConstructor
public class MinioOssService implements OssService {

    private final MinioClient minioClient;
    private final MinioOssProperties properties;

    @Override
    public String provider() {
        return "minio";
    }

    @Override
    public String upload(InputStream inputStream, long size, String contentType, String objectName) {
        String safeObjectName = normalizeObjectName(objectName);
        try {
            minioClient.putObject(PutObjectArgs.builder()
                    .bucket(properties.getBucket())
                    .object(safeObjectName)
                    .contentType(contentType)
                    .stream(inputStream, size, -1)
                    .build());
            return getUrl(safeObjectName);
        } catch (Exception e) {
            throw new OssException("MinIO 文件上传失败", e);
        }
    }

    @Override
    public void delete(String objectName) {
        String safeObjectName = normalizeObjectName(objectName);
        try {
            minioClient.removeObject(RemoveObjectArgs.builder()
                    .bucket(properties.getBucket())
                    .object(safeObjectName)
                    .build());
        } catch (Exception e) {
            throw new OssException("MinIO 文件删除失败", e);
        }
    }

    @Override
    public String getUrl(String objectName) {
        String safeObjectName = normalizeObjectName(objectName);
        String baseUrl = StringUtils.hasText(properties.getPublicUrl())
                ? properties.getPublicUrl()
                : properties.getEndpoint();
        return trimTrailingSlash(baseUrl) + "/" + properties.getBucket() + "/" + safeObjectName;
    }

    private String normalizeObjectName(String objectName) {
        if (!StringUtils.hasText(objectName)
                || objectName.startsWith("/")
                || objectName.contains("\\")
                || objectName.contains("..")) {
            throw new IllegalArgumentException("非法对象名称");
        }
        return objectName;
    }

    private String trimTrailingSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }
}
