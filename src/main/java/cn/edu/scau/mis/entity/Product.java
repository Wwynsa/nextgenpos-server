package cn.edu.scau.mis.entity;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class Product implements Serializable {

    private Long id;
    private Long categoryId;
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