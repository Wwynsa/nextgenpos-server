package cn.edu.scau.mis.service;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.common.oss.ImageType;
import cn.edu.scau.mis.common.oss.OssUploadProperties;
import cn.edu.scau.mis.dto.OssUploadResponse;
import cn.edu.scau.mis.oss.OssException;
import cn.edu.scau.mis.oss.OssService;
import cn.edu.scau.mis.oss.OssServiceFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductImageService {

    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final OssServiceFactory ossServiceFactory;
    private final OssUploadProperties uploadProperties;

    public OssUploadResponse upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "请选择要上传的图片");
        }
        if (file.getSize() > uploadProperties.getMaxImageSizeBytes()) {
            long maxMegabytes = Math.max(1, uploadProperties.getMaxImageSizeBytes() / 1024 / 1024);
            throw new BusinessException(400, "图片大小不能超过 " + maxMegabytes + "MB");
        }

        ImageType imageType = detectImageType(file);
        String objectName = buildObjectName(imageType);
        OssService ossService = ossServiceFactory.current();
        try (InputStream inputStream = file.getInputStream()) {
            String url = ossService.upload(inputStream, file.getSize(), imageType.getContentType(), objectName);
            return new OssUploadResponse(objectName, url);
        } catch (IOException | OssException e) {
            log.error("商品图片上传失败", e);
            throw new BusinessException(500, "图片上传失败，请检查对象存储服务");
        }
    }

    public void delete(String objectName) {
        String productDirectory = uploadProperties.getProductDirectory();
        if (!StringUtils.hasText(objectName)
                || !objectName.startsWith(productDirectory + "/")
                || objectName.contains("..")
                || objectName.contains("\\")) {
            throw new BusinessException(400, "非法图片对象名称");
        }
        try {
            ossServiceFactory.current().delete(objectName);
        } catch (OssException e) {
            log.error("商品图片删除失败: {}", objectName, e);
            throw new BusinessException(500, "图片删除失败，请检查对象存储服务");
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
}
