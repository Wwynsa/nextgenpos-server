package cn.edu.scau.mis.salereturn.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("sale_return")
public class SaleReturnPO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private String returnNo;
    private Long saleId;
    private BigDecimal refundAmount;
    private String reason;
    private LocalDateTime createdAt;
}
