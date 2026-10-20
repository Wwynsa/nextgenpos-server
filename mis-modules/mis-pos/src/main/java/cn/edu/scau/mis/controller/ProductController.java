package cn.edu.scau.mis.controller;

import cn.edu.scau.mis.common.Result;
import cn.edu.scau.mis.dto.ProductDTO;
import cn.edu.scau.mis.dto.ProductQuery;
import cn.edu.scau.mis.dto.ProductVO;
import cn.edu.scau.mis.service.ProductService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "商品管理")
@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Operation(summary = "新增商品")
    @PostMapping
    public Result<Long> create(@Valid @RequestBody ProductDTO dto) {
        return Result.success("新增成功", productService.create(dto));
    }

    @Operation(summary = "更新商品")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody ProductDTO dto) {
        productService.update(id, dto);
        return Result.success();
    }

    @Operation(summary = "删除商品")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        productService.delete(id);
        return Result.success();
    }

    @Operation(summary = "查询商品详情")
    @GetMapping("/{id}")
    public Result<ProductVO> get(@PathVariable Long id) {
        return Result.success(productService.getById(id));
    }

    @Operation(summary = "分页/条件查询商品列表")
    @GetMapping
    public Result<Map<String, Object>> list(ProductQuery query) {
        Page<ProductVO> page = productService.page(query);
        Map<String, Object> data = new HashMap<>();
        data.put("list", page.getRecords());
        data.put("total", page.getTotal());
        data.put("pageNum", page.getCurrent());
        data.put("pageSize", page.getSize());
        return Result.success(data);
    }

    @Operation(summary = "MyBatis-Plus 分页查询商品")
    @GetMapping("/page")
    public Result<Page<ProductVO>> page(ProductQuery query) {
        return Result.success(productService.page(query));
    }
}
