package cn.edu.scau.mis.salereturn.infrastructure.persistence.po;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ReturnableSaleSummaryPO {

    private Long saleId;
    private String saleNo;
    private BigDecimal totalAmount;
    private LocalDateTime createdAt;
    private Integer returnableQuantity;
}
