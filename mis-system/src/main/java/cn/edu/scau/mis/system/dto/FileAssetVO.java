package cn.edu.scau.mis.system.dto;

import java.time.Instant;

public record FileAssetVO(
        String objectName,
        String url,
        long size,
        Instant lastModified
) {
}
