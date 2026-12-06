package cn.edu.scau.mis.sale.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("sale_item")
public class SaleItemPO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long saleId;
    private Long productId;
    private String productName;
    private BigDecimal price;
    private Integer quantity;
    private Integer returnedQuantity;
    private BigDecimal subtotal;
}
