package cn.edu.scau.mis;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.common.oss.OssUploadProperties;
import cn.edu.scau.mis.dto.OssUploadResponse;
import cn.edu.scau.mis.oss.OssService;
import cn.edu.scau.mis.oss.OssServiceFactory;
import cn.edu.scau.mis.service.ProductImageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProductImageServiceTest {

    private static final byte[] PNG_BYTES = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAusB9Wl2nWQAAAAASUVORK5CYII=");

    private OssServiceFactory ossServiceFactory;
    private OssService ossService;
    private ProductImageService productImageService;

    @BeforeEach
    void setUp() {
        OssUploadProperties properties = new OssUploadProperties();
        properties.setProductDirectory("products");
        properties.setMaxImageSizeBytes(5 * 1024 * 1024);

        ossServiceFactory = mock(OssServiceFactory.class);
        ossService = mock(OssService.class);
        when(ossServiceFactory.current()).thenReturn(ossService);
        productImageService = new ProductImageService(ossServiceFactory, properties);
    }

    @Test
    void shouldUploadPngWithDetectedContentType() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "test.txt", "text/plain", PNG_BYTES);
        when(ossService.upload(any(), eq((long) PNG_BYTES.length), eq("image/png"),
                startsWith("products/"))).thenReturn("http://localhost:9000/products/test.png");

        OssUploadResponse response = productImageService.upload(file);

        assertTrue(response.objectName().startsWith("products/"));
        assertTrue(response.objectName().endsWith(".png"));
        assertEquals("http://localhost:9000/products/test.png", response.url());
        verify(ossService).upload(any(), eq((long) PNG_BYTES.length), eq("image/png"),
                startsWith("products/"));
    }

    @Test
    void shouldRejectNonImageContent() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "fake.png", "image/png", "not an image".getBytes());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> productImageService.upload(file));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("仅支持"));
    }

    @Test
    void shouldRejectOversizedImageBeforeUpload() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "large.png", "image/png", new byte[5 * 1024 * 1024 + 1]);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> productImageService.upload(file));

        assertEquals(400, exception.getCode());
        assertTrue(exception.getMessage().contains("5MB"));
    }
}
