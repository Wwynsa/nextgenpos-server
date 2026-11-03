package cn.edu.scau.mis.mapper;

import cn.edu.scau.mis.entity.SaleItem;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface SaleItemMapper extends BaseMapper<SaleItem> {

    int insertBatch(@Param("items") List<SaleItem> items);
}
