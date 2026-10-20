package cn.edu.scau.mis.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductDTO {

    private Long id;

    @NotNull(message = "分类ID不能为空")
    private Long categoryId;

    @NotBlank(message = "商品编码不能为空")
    @Size(max = 64, message = "商品编码长度不能超过64")
    private String itemId;

    @NotBlank(message = "商品名称不能为空")
    @Size(max = 128, message = "商品名称长度不能超过128")
    private String name;

    @Size(max = 500, message = "商品描述长度不能超过500")
    private String description;

    @Size(max = 500, message = "主图地址长度不能超过500")
    private String mainImageUrl;

    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.00", message = "价格不能为负数")
    private BigDecimal price;

    @NotNull(message = "库存不能为空")
    @Min(value = 0, message = "库存不能为负数")
    private Integer stock;

    @Size(max = 16, message = "单位长度不能超过16")
    private String unit;

    private Integer status;
}