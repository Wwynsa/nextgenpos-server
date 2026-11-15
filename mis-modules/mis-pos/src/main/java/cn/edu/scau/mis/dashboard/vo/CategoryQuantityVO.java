package cn.edu.scau.mis.dashboard.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CategoryQuantityVO {

    private Long categoryId;
    private String categoryName;
    private Long quantity;
}
