package cn.edu.scau.mis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("product")
public class Product implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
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
