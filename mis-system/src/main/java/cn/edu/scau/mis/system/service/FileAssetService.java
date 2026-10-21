package cn.edu.scau.mis.system.service;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.common.oss.ImageType;
import cn.edu.scau.mis.common.oss.OssUploadProperties;
import cn.edu.scau.mis.oss.OssException;
import cn.edu.scau.mis.oss.OssServiceFactory;
import cn.edu.scau.mis.system.dto.FileAssetVO;
import cn.edu.scau.mis.system.dto.FileUploadResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class FileAssetService {

    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final OssServiceFactory ossServiceFactory;
    private final OssUploadProperties uploadProperties;

    public List<FileAssetVO> listImages() {
        String prefix = uploadProperties.getProductDirectory() + "/";
        try {
            return ossServiceFactory.current().list(prefix).stream()
                    .filter(item -> ImageType.isSupportedFileName(item.objectName()))
                    .map(item -> new FileAssetVO(
                            item.objectName(),
                            item.url(),
                            item.size(),
                            item.lastModified()))
                    .toList();
        } catch (OssException e) {
            log.error("图片资源列表查询失败", e);
            throw new BusinessException(500, "图片资源列表查询失败，请检查对象存储服务");
        }
    }

    public FileUploadResponse upload(MultipartFile file) {
        validateFile(file);
        ImageType imageType = detectImageType(file);
        String objectName = buildObjectName(imageType);
        try (InputStream inputStream = file.getInputStream()) {
            String url = ossServiceFactory.current().upload(
                    inputStream, file.getSize(), imageType.getContentType(), objectName);
            return new FileUploadResponse(objectName, url);
        } catch (IOException | OssException e) {
            log.error("图片资源上传失败", e);
            throw new BusinessException(500, "图片上传失败，请检查对象存储服务");
        }
    }

    public void delete(String objectName) {
        validateObjectName(objectName);
        try {
            ossServiceFactory.current().delete(objectName);
        } catch (OssException e) {
            log.error("图片资源删除失败: {}", objectName, e);
            throw new BusinessException(500, "图片删除失败，请检查对象存储服务");
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的图片");
        }
        if (file.getSize() > uploadProperties.getMaxImageSizeBytes()) {
            long maxMegabytes = Math.max(1, uploadProperties.getMaxImageSizeBytes() / 1024 / 1024);
            throw new BusinessException(400, "图片大小不能超过 " + maxMegabytes + "MB");
        }
    }

    private ImageType detectImageType(MultipartFile file) {
        byte[] header = new byte[12];
        int length;
        try (InputStream inputStream = file.getInputStream()) {
            length = inputStream.readNBytes(header, 0, header.length);
        } catch (IOException e) {
            throw new BusinessException(400, "无法读取上传文件");
        }
        ImageType imageType = ImageType.detect(header, length);
        if (imageType == null) {
            throw new BusinessException(400, "仅支持 JPG、PNG、GIF、WebP 图片");
        }
        return imageType;
    }

    private String buildObjectName(ImageType imageType) {
        return uploadProperties.getProductDirectory()
                + "/"
                + LocalDate.now().format(DATE_PATH)
                + "/"
                + UUID.randomUUID().toString().replace("-", "")
                + "."
                + imageType.getExtension();
    }

    private void validateObjectName(String objectName) {
        String prefix = uploadProperties.getProductDirectory() + "/";
        if (!StringUtils.hasText(objectName)
                || !objectName.startsWith(prefix)
                || objectName.contains("..")
                || objectName.contains("\\")) {
            throw new BusinessException(400, "非法图片对象名称");
        }
    }
}
