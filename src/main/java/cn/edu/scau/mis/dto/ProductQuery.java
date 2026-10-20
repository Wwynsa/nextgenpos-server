package cn.edu.scau.mis.dto;

import lombok.Data;

@Data
public class ProductQuery {

    private Long categoryId;

    /** 商品编码，精确匹配（前端按 itemId 查询商品用） */
    private String itemId;

    private String name;
    private Integer status;
    private Integer pageNum = 1;
    private Integer pageSize = 10;

    /** MyBatis 用的 offset，自动计算 */
    public Integer getOffset() {
        if (pageNum == null || pageSize == null) {
            return 0;
        }
        return (pageNum - 1) * pageSize;
    }
}
