package cn.edu.scau.mis.dashboard.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategorySalesVO {

    private Long categoryId;
    private String categoryName;
    private BigDecimal salesAmount;
}
