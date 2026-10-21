package cn.edu.scau.mis.oss;

import java.io.InputStream;
import java.util.List;

/**
 * 对象存储策略接口。新增云厂商时实现该接口即可，无需修改上传控制器。
 */
public interface OssService {

    String provider();

    String upload(InputStream inputStream, long size, String contentType, String objectName);

    void delete(String objectName);

    String getUrl(String objectName);

    List<OssObjectInfo> list(String prefix);
}
