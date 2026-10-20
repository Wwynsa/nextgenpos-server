package cn.edu.scau.mis.controller;

import cn.edu.scau.mis.common.Result;
import cn.edu.scau.mis.dto.OssUploadResponse;
import cn.edu.scau.mis.service.ProductImageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "对象存储")
@RestController
@RequestMapping("/api/oss")
@RequiredArgsConstructor
public class OssController {

    private final ProductImageService productImageService;

    @Operation(summary = "上传商品图片")
    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<OssUploadResponse> upload(@RequestPart("file") MultipartFile file) {
        return Result.success("上传成功", productImageService.upload(file));
    }

    @Operation(summary = "删除商品图片")
    @DeleteMapping("/images")
    public Result<Void> delete(@RequestParam String objectName) {
        productImageService.delete(objectName);
        return Result.success();
    }
}
