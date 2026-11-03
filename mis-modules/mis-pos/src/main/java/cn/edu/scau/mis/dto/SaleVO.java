package cn.edu.scau.mis.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Schema(description = "销售单详情")
public class SaleVO {

    private Long saleId;
    private String saleNo;
    private String status;
    private BigDecimal totalAmount;
    private BigDecimal cashTendered;
    private BigDecimal changeAmount;
    private String paymentMethod;
    private LocalDateTime createdAt;
    private List<SaleItemVO> items;
}
