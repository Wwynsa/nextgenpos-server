package cn.edu.scau.mis.system.controller;

import cn.edu.scau.mis.common.Result;
import cn.edu.scau.mis.system.dto.FileAssetVO;
import cn.edu.scau.mis.system.dto.FileUploadResponse;
import cn.edu.scau.mis.system.service.FileAssetService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Tag(name = "文件资源管理")
@RestController
@RequestMapping("/api/files")
@RequiredArgsConstructor
public class FileAssetController {

    private final FileAssetService fileAssetService;

    @Operation(summary = "查询图片资源")
    @GetMapping("/images")
    public Result<List<FileAssetVO>> listImages() {
        return Result.success(fileAssetService.listImages());
    }

    @Operation(summary = "上传图片资源")
    @PostMapping(value = "/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<FileUploadResponse> upload(@RequestPart("file") MultipartFile file) {
        return Result.success("上传成功", fileAssetService.upload(file));
    }

    @Operation(summary = "删除图片资源")
    @DeleteMapping("/images")
    public Result<Void> delete(@RequestParam String objectName) {
        fileAssetService.delete(objectName);
        return Result.success();
    }
}
