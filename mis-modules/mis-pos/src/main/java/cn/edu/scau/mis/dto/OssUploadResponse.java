package cn.edu.scau.mis.dto;

import java.io.Serializable;

public record OssUploadResponse(String objectName, String url) implements Serializable {
}
