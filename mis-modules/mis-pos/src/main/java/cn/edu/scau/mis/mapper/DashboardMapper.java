package cn.edu.scau.mis.mapper;

import cn.edu.scau.mis.dashboard.vo.CategoryQuantityVO;
import cn.edu.scau.mis.dashboard.vo.CategorySalesVO;
import cn.edu.scau.mis.dashboard.vo.MonthlySalesVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface DashboardMapper {

    List<CategorySalesVO> sumSalesAmountByCategory(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );

    List<MonthlySalesVO> sumSalesAmountByMonth(@Param("year") int year);

    List<CategoryQuantityVO> sumQuantityByCategory(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime
    );
}
