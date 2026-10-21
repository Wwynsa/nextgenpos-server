package cn.edu.scau.mis.system;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.common.oss.OssUploadProperties;
import cn.edu.scau.mis.oss.OssObjectInfo;
import cn.edu.scau.mis.oss.OssService;
import cn.edu.scau.mis.oss.OssServiceFactory;
import cn.edu.scau.mis.system.dto.FileAssetVO;
import cn.edu.scau.mis.system.dto.FileUploadResponse;
import cn.edu.scau.mis.system.service.FileAssetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.time.Instant;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class FileAssetServiceTest {

    private static final byte[] PNG_BYTES = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAusB9Wl2nWQAAAAASUVORK5CYII=");

    private OssService ossService;
    private FileAssetService fileAssetService;

    @BeforeEach
    void setUp() {
        OssUploadProperties properties = new OssUploadProperties();
        properties.setProductDirectory("products");
        properties.setMaxImageSizeBytes(5 * 1024 * 1024);

        OssServiceFactory factory = mock(OssServiceFactory.class);
        ossService = mock(OssService.class);
        when(factory.current()).thenReturn(ossService);
        fileAssetService = new FileAssetService(factory, properties);
    }

    @Test
    void shouldListOnlySupportedImages() {
        when(ossService.list("products/")).thenReturn(List.of(
                new OssObjectInfo(
                        "products/2026/10/21/a.png",
                        100,
                        Instant.parse("2026-10-21T08:00:00Z"),
                        "http://localhost:9000/mis-images/products/2026/10/21/a.png"),
                new OssObjectInfo(
                        "products/2026/10/21/readme.txt",
                        10,
                        Instant.parse("2026-10-21T08:00:00Z"),
                        "http://localhost:9000/mis-images/products/2026/10/21/readme.txt")));

        List<FileAssetVO> assets = fileAssetService.listImages();

        assertEquals(1, assets.size());
        assertEquals("products/2026/10/21/a.png", assets.get(0).objectName());
    }

    @Test
    void shouldUploadDetectedImageType() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "fake.txt", "text/plain", PNG_BYTES);
        when(ossService.upload(
                any(),
                eq((long) PNG_BYTES.length),
                eq("image/png"),
                startsWith("products/")))
                .thenReturn("http://localhost:9000/mis-images/products/test.png");

        FileUploadResponse response = fileAssetService.upload(file);

        assertTrue(response.objectName().startsWith("products/"));
        assertTrue(response.objectName().endsWith(".png"));
        assertEquals("http://localhost:9000/mis-images/products/test.png", response.url());
    }

    @Test
    void shouldRejectObjectOutsideProductDirectory() {
        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> fileAssetService.delete("other/test.png"));

        assertEquals(400, exception.getCode());
    }

    @Test
    void shouldDeleteProductImageObject() {
        fileAssetService.delete("products/2026/10/21/a.png");

        verify(ossService).delete("products/2026/10/21/a.png");
    }
}
