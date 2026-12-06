package cn.edu.scau.mis.salereturn.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sale_refund")
public class SaleRefundPO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long returnId;
    private Long saleId;
    private String method;
    private BigDecimal amount;
    private LocalDateTime refundedAt;
}
