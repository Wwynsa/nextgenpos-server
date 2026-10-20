package cn.edu.scau.mis.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ProductVO {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private String itemId;
    private String name;
    private String description;
    private String mainImageUrl;
    private BigDecimal price;
    private Integer stock;
    private String unit;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}