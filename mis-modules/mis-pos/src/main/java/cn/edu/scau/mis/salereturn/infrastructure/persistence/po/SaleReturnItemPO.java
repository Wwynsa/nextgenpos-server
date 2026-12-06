package cn.edu.scau.mis.salereturn.infrastructure.persistence.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("sale_return_item")
public class SaleReturnItemPO {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;
    private Long returnId;
    private Long saleItemId;
    private Long productId;
    private String productName;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal refundSubtotal;
}
