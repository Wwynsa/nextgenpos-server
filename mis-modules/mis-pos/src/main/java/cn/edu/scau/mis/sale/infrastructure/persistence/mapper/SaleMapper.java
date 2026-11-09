package cn.edu.scau.mis.sale.infrastructure.persistence.mapper;

import cn.edu.scau.mis.sale.infrastructure.persistence.po.SalePO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;

@Mapper
public interface SaleMapper extends BaseMapper<SalePO> {

    @Update("""
            UPDATE sale
            SET total_amount = #{totalAmount}
            WHERE id = #{saleId}
              AND status = 'PENDING'
            """)
    int updatePendingTotal(
            @Param("saleId") Long saleId,
            @Param("totalAmount") BigDecimal totalAmount
    );

    @Update("""
            UPDATE sale
            SET total_amount = #{totalAmount}, status = 'ENDED'
            WHERE id = #{saleId}
              AND status = 'PENDING'
            """)
    int endIfPending(
            @Param("saleId") Long saleId,
            @Param("totalAmount") BigDecimal totalAmount
    );

    @Update("""
            UPDATE sale
            SET status = 'PAID'
            WHERE id = #{saleId}
              AND status = 'ENDED'
            """)
    int markPaidIfEnded(@Param("saleId") Long saleId);

    @Select("""
            <script>
            SELECT DISTINCT s.id, s.sale_no, s.total_amount, s.status, s.created_at
            FROM sale s
            LEFT JOIN sale_item item ON item.sale_id = s.id
            WHERE s.status IN ('PENDING', 'ENDED')
            <if test="status != null and status != ''">
              AND s.status = #{status}
            </if>
            <if test="keyword != null and keyword != ''">
              AND (
                s.sale_no LIKE CONCAT('%', #{keyword}, '%')
                OR item.product_name LIKE CONCAT('%', #{keyword}, '%')
              )
            </if>
            ORDER BY s.created_at DESC, s.id DESC
            </script>
            """)
    Page<SalePO> selectUnpaidPage(
            Page<SalePO> page,
            @Param("status") String status,
            @Param("keyword") String keyword
    );
}
