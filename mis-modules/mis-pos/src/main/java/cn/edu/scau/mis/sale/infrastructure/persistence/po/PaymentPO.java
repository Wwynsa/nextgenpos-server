package cn.edu.scau.mis.sale.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("payment")
public class PaymentPO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long saleId;
    private String method;
    private String paymentNo;
    private String channelTradeNo;
    private BigDecimal amount;
    private BigDecimal tendered;
    private BigDecimal changeAmount;
    private LocalDateTime createdAt;
}
