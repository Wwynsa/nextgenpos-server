package cn.edu.scau.mis.sale.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sale")
public class SalePO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String saleNo;
    private BigDecimal totalAmount;
    private String status;
    private LocalDateTime createdAt;
}
