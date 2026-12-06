package cn.edu.scau.mis.salereturn.infrastructure.persistence.repository;

import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.sale.infrastructure.persistence.mapper.SaleItemMapper;
import cn.edu.scau.mis.sale.infrastructure.persistence.po.SaleItemPO;
import cn.edu.scau.mis.salereturn.domain.ReturnableSaleSummary;
import cn.edu.scau.mis.salereturn.domain.SaleReturn;
import cn.edu.scau.mis.salereturn.domain.SaleReturnItem;
import cn.edu.scau.mis.salereturn.domain.exception.ReturnDomainException;
import cn.edu.scau.mis.salereturn.domain.repository.SaleReturnRepository;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.assembler.SaleReturnPersistenceAssembler;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.mapper.SaleReturnItemMapper;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.mapper.SaleReturnMapper;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.po.ReturnableSaleSummaryPO;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.po.SaleReturnItemPO;
import cn.edu.scau.mis.salereturn.infrastructure.persistence.po.SaleReturnPO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class MybatisSaleReturnRepository implements SaleReturnRepository {

    private final SaleReturnMapper saleReturnMapper;
    private final SaleReturnItemMapper saleReturnItemMapper;
    private final SaleItemMapper saleItemMapper;
    private final SaleReturnPersistenceAssembler assembler;

    @Override
    public boolean reserveReturnQuantity(Long saleId, Long saleItemId, int quantity) {
        return saleReturnMapper.reserveReturnQuantity(saleId, saleItemId, quantity) == 1;
    }

    @Override
    public SaleReturn save(SaleReturn saleReturn) {
        SaleReturnPO returnPO = assembler.toPO(saleReturn);
        if (saleReturnMapper.insert(returnPO) != 1) {
            throw new ReturnDomainException(500, "退货单保存失败");
        }
        saleReturn.assignPersistenceId(returnPO.getId());
        for (SaleReturnItem item : saleReturn.getItems()) {
            SaleReturnItemPO itemPO = assembler.toPO(saleReturn.getId(), item);
            if (saleReturnItemMapper.insert(itemPO) != 1) {
                throw new ReturnDomainException(500, "退货明细保存失败");
            }
            item.assignPersistenceId(itemPO.getId());
        }
        return saleReturn;
    }

    @Override
    public Map<Long, Integer> findReturnedQuantities(Long saleId) {
        List<SaleItemPO> items = saleItemMapper.selectList(
                Wrappers.lambdaQuery(SaleItemPO.class)
                        .eq(SaleItemPO::getSaleId, saleId)
        );
        return items.stream().collect(Collectors.toMap(
                SaleItemPO::getId,
                item -> item.getReturnedQuantity() == null ? 0 : item.getReturnedQuantity()
        ));
    }

    @Override
    public PageResult<ReturnableSaleSummary> findPaidSales(
            String keyword,
            long pageNum,
            long pageSize
    ) {
        Page<ReturnableSaleSummaryPO> page = saleReturnMapper.selectPaidSalePage(
                new Page<>(pageNum, pageSize),
                keyword == null || keyword.isBlank() ? null : keyword.trim()
        );
        List<ReturnableSaleSummary> records = page.getRecords().stream()
                .map(assembler::toDomain)
                .toList();
        return new PageResult<>(records, page.getTotal(), page.getCurrent(), page.getSize());
    }
}
