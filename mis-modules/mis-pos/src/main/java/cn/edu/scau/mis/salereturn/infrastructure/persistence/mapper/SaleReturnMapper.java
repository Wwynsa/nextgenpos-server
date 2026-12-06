package cn.edu.scau.mis.salereturn.infrastructure.persistence.mapper;

import cn.edu.scau.mis.salereturn.infrastructure.persistence.po.ReturnableSaleSummaryPO;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.po.SaleReturnPO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SaleReturnMapper extends BaseMapper<SaleReturnPO> {

    @Update("""
            UPDATE sale_item
            SET returned_quantity = returned_quantity + #{quantity}
            WHERE id = #{saleItemId}
              AND sale_id = #{saleId}
              AND quantity - returned_quantity >= #{quantity}
            """)
    int reserveReturnQuantity(
            @Param("saleId") Long saleId,
            @Param("saleItemId") Long saleItemId,
            @Param("quantity") int quantity
    );

    @Select("""
            <script>
            SELECT s.id AS sale_id,
                   s.sale_no,
                   s.total_amount,
                   p.created_at,
                   COALESCE(SUM(si.quantity - si.returned_quantity), 0)
                       AS returnable_quantity
            FROM sale s
            JOIN payment p ON p.sale_id = s.id
            JOIN sale_item si ON si.sale_id = s.id
            WHERE s.status = 'PAID'
            <if test="keyword != null and keyword != ''">
              AND (
                s.sale_no LIKE CONCAT('%', #{keyword}, '%')
                OR EXISTS (
                    SELECT 1
                    FROM sale_item search_item
                    WHERE search_item.sale_id = s.id
                      AND search_item.product_name LIKE CONCAT('%', #{keyword}, '%')
                )
              )
            </if>
            GROUP BY s.id, s.sale_no, s.total_amount, p.created_at
            HAVING returnable_quantity &gt; 0
            ORDER BY p.created_at DESC, s.id DESC
            </script>
            """)
    Page<ReturnableSaleSummaryPO> selectPaidSalePage(
            Page<ReturnableSaleSummaryPO> page,
            @Param("keyword") String keyword
    );
}
