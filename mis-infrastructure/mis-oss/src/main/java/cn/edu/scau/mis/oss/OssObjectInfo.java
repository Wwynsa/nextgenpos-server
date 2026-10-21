package cn.edu.scau.mis.oss;

import java.time.Instant;

public record OssObjectInfo(
        String objectName,
        long size,
        Instant lastModified,
        String url
) {
}
