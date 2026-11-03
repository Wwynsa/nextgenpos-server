package cn.edu.scau.mis.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("payment")
public class Payment implements Serializable {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long saleId;
    private String method;
    private BigDecimal amount;
    private BigDecimal tendered;
    private BigDecimal changeAmount;
    private LocalDateTime createdAt;
}
