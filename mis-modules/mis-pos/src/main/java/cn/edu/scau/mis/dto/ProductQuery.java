package cn.edu.scau.mis.dto;

import lombok.Data;

@Data
public class ProductQuery {

    private Long categoryId;

    /** 商品编码，精确匹配（前端按 itemId 查询商品用） */
    private String itemId;

    private String name;
    private Integer status;

    /** 页码从 1 开始，由 Service 统一兜底。 */
    private Integer pageNum = 1;

    /** 每页条数，由 Service 统一限制上限。 */
    private Integer pageSize = 10;
}
