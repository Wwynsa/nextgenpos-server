package cn.edu.scau.mis.sale.infrastructure.persistence.repository;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.pricing.PricingResult;
import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.sale.domain.repository.SaleRepository;
import cn.edu.scau.mis.sale.domain.repository.UnpaidSaleQuery;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.sale.infrastructure.persistence.assembler.SalePersistenceAssembler;
import cn.edu.scau.mis.sale.infrastructure.persistence.mapper.SaleItemMapper;
import cn.edu.scau.mis.sale.infrastructure.persistence.mapper.SaleMapper;
import cn.edu.scau.mis.sale.infrastructure.persistence.po.SaleItemPO;
import cn.edu.scau.mis.sale.infrastructure.persistence.po.SalePO;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
@RequiredArgsConstructor
public class MybatisSaleRepository implements SaleRepository {

    private final SaleMapper saleMapper;
    private final SaleItemMapper saleItemMapper;
    private final SalePersistenceAssembler assembler;

    @Override
    public Sale create(Sale sale) {
        SalePO po = assembler.toPO(sale);
        if (saleMapper.insert(po) != 1) {
            throw new SaleDomainException(500, "销售单保存失败");
        }
        sale.assignPersistenceId(po.getId());
        return sale;
    }

    @Override
    public Optional<Sale> findById(Long saleId) {
        SalePO po = saleMapper.selectById(saleId);
        if (po == null) {
            return Optional.empty();
        }
        List<SaleItemPO> items = saleItemMapper.selectList(
                Wrappers.lambdaQuery(SaleItemPO.class)
                        .eq(SaleItemPO::getSaleId, saleId)
                        .orderByAsc(SaleItemPO::getId)
        );
        return Optional.of(assembler.toDomain(po, items));
    }

    @Override
    public void updatePending(Sale sale) {
        if (saleMapper.updatePendingTotal(
                sale.getId(),
                sale.getOriginalTotal().getAmount(),
                sale.getTotal().getAmount()
        ) != 1) {
            throw new SaleDomainException(409, "订单状态已变化，不能修改");
        }
        for (SaleItem item : sale.getItems()) {
            SaleItemPO po = assembler.toPO(sale.getId(), item);
            if (item.getId() == null) {
                if (saleItemMapper.insert(po) != 1) {
                    throw new SaleDomainException(500, "销售明细保存失败");
                }
                item.assignPersistenceId(po.getId());
            } else if (saleItemMapper.updateById(po) != 1) {
                throw new SaleDomainException(409, "销售明细已变化，请刷新后重试");
            }
        }
    }

    @Override
    public boolean endIfPending(Long saleId, Money total) {
        return saleMapper.endIfPending(saleId, total.getAmount(), total.getAmount()) == 1;
    }

    @Override
    public boolean applyPricingIfEnded(Long saleId, PricingResult pricing) {
        return saleMapper.applyPricingIfEnded(
                saleId,
                pricing.strategyCode(),
                pricing.strategyName(),
                pricing.discountAmount().getAmount(),
                pricing.finalAmount().getAmount(),
                pricing.finalAmount().getAmount()
        ) == 1;
    }

    @Override
    public boolean markPaidIfEnded(Long saleId) {
        return saleMapper.markPaidIfEnded(saleId) == 1;
    }

    @Override
    public PageResult<Sale> findUnpaid(UnpaidSaleQuery query) {
        String status = query.status() == null ? null : query.status().name();
        Page<SalePO> page = saleMapper.selectUnpaidPage(
                new Page<>(query.pageNum(), query.pageSize()),
                status,
                query.keyword()
        );
        List<Long> saleIds = page.getRecords().stream().map(SalePO::getId).toList();
        Map<Long, List<SaleItemPO>> itemsBySaleId = saleIds.isEmpty()
                ? Map.of()
                : saleItemMapper.selectList(
                        Wrappers.lambdaQuery(SaleItemPO.class)
                                .in(SaleItemPO::getSaleId, saleIds)
                                .orderByAsc(SaleItemPO::getId)
                ).stream().collect(Collectors.groupingBy(SaleItemPO::getSaleId));
        Map<Long, SalePO> salesById = page.getRecords().stream()
                .collect(Collectors.toMap(SalePO::getId, Function.identity()));
        List<Sale> sales = saleIds.stream()
                .map(id -> assembler.toDomain(salesById.get(id), itemsBySaleId.getOrDefault(id, List.of())))
                .toList();
        return new PageResult<>(sales, page.getTotal(), page.getCurrent(), page.getSize());
    }
}
