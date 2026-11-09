package cn.edu.scau.mis.sale.infrastructure.persistence.mapper;

import cn.edu.scau.mis.sale.infrastructure.persistence.po.SaleItemPO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SaleItemMapper extends BaseMapper<SaleItemPO> {
}
