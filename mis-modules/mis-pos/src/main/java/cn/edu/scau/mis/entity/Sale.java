package cn.edu.scau.mis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sale")
public class Sale implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String saleNo;
    private BigDecimal totalAmount;
    private String status;
    private LocalDateTime createdAt;
}
