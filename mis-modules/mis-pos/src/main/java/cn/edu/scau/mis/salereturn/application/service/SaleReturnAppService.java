package cn.edu.scau.mis.salereturn.application.service;

import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.sale.domain.repository.SaleRepository;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.sale.domain.sale.SaleStatus;
import cn.edu.scau.mis.salereturn.application.command.CreateSaleReturnCommand;
import cn.edu.scau.mis.salereturn.application.command.ReturnRequestLine;
import cn.edu.scau.mis.salereturn.application.result.ReturnableSaleDetail;
import cn.edu.scau.mis.salereturn.application.result.SaleReturnDetail;
import cn.edu.scau.mis.salereturn.domain.ReturnableSaleSummary;
import cn.edu.scau.mis.salereturn.domain.SaleRefund;
import cn.edu.scau.mis.salereturn.domain.SaleReturn;
import cn.edu.scau.mis.salereturn.domain.SaleReturnItem;
import cn.edu.scau.mis.salereturn.domain.exception.ReturnDomainException;
import cn.edu.scau.mis.salereturn.domain.repository.ReturnInventoryRepository;
import cn.edu.scau.mis.salereturn.domain.repository.SaleRefundRepository;
import cn.edu.scau.mis.salereturn.domain.repository.SaleReturnRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SaleReturnAppService {

    private static final DateTimeFormatter RETURN_NO_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final SaleRepository saleRepository;
    private final SaleReturnRepository saleReturnRepository;
    private final SaleRefundRepository saleRefundRepository;
    private final ReturnInventoryRepository returnInventoryRepository;

    @Transactional(rollbackFor = Exception.class)
    public SaleReturnDetail createReturn(CreateSaleReturnCommand command) {
        if (command == null || command.saleId() == null) {
            throw new ReturnDomainException("原销售单不能为空");
        }
        if (command.items() == null || command.items().isEmpty()) {
            throw new ReturnDomainException("退货明细不能为空");
        }
        Sale sale = requirePaidSale(command.saleId());
        Map<Long, SaleItem> saleItems = sale.getItems().stream()
                .collect(Collectors.toMap(SaleItem::getId, Function.identity()));
        Map<Long, Integer> requestedQuantities = mergeRequestedQuantities(command.items());

        List<SaleReturnItem> returnItems = requestedQuantities.entrySet().stream()
                .map(entry -> {
                    SaleItem saleItem = saleItems.get(entry.getKey());
                    if (saleItem == null) {
                        throw new ReturnDomainException(
                                "退货明细不属于原销售单: " + entry.getKey()
                        );
                    }
                    return SaleReturnItem.fromSaleItem(saleItem, entry.getValue());
                })
                .toList();

        LocalDateTime now = LocalDateTime.now();
        SaleReturn saleReturn = SaleReturn.create(
                generateReturnNo(now),
                sale.getId(),
                returnItems,
                command.reason(),
                now
        );

        for (SaleReturnItem item : returnItems) {
            if (!saleReturnRepository.reserveReturnQuantity(
                    sale.getId(),
                    item.getSaleItemId(),
                    item.getQuantity()
            )) {
                throw new ReturnDomainException(
                        409,
                        item.getProductName() + " 的可退数量已变化，请刷新后重试"
                );
            }
        }

        saleReturnRepository.save(saleReturn);
        SaleRefund refund = saleRefundRepository.save(SaleRefund.cash(
                saleReturn.getId(),
                sale.getId(),
                saleReturn.getRefundAmount(),
                now
        ));
        for (SaleReturnItem item : returnItems) {
            if (!returnInventoryRepository.increaseStock(
                    item.getProductId(),
                    item.getQuantity()
            )) {
                throw new ReturnDomainException(
                        409,
                        "商品不存在，无法恢复库存: " + item.getProductName()
                );
            }
        }
        return new SaleReturnDetail(sale, saleReturn, refund);
    }

    @Transactional(readOnly = true)
    public ReturnableSaleDetail getReturnableSale(Long saleId) {
        Sale sale = requirePaidSale(saleId);
        return new ReturnableSaleDetail(
                sale,
                saleReturnRepository.findReturnedQuantities(saleId)
        );
    }

    @Transactional(readOnly = true)
    public PageResult<ReturnableSaleSummary> findPaidSales(
            String keyword,
            long pageNum,
            long pageSize
    ) {
        long normalizedPage = Math.max(pageNum, 1);
        long normalizedSize = Math.min(Math.max(pageSize, 1), 100);
        return saleReturnRepository.findPaidSales(
                keyword,
                normalizedPage,
                normalizedSize
        );
    }

    private Sale requirePaidSale(Long saleId) {
        Sale sale = saleRepository.findById(saleId)
                .orElseThrow(() -> new ReturnDomainException(404, "销售单不存在: " + saleId));
        if (sale.getStatus() != SaleStatus.PAID) {
            throw new ReturnDomainException("只有已支付订单可以退货");
        }
        return sale;
    }

    private Map<Long, Integer> mergeRequestedQuantities(List<ReturnRequestLine> lines) {
        Map<Long, Integer> result = new LinkedHashMap<>();
        for (ReturnRequestLine line : lines) {
            if (line == null || line.saleItemId() == null) {
                throw new ReturnDomainException("退货明细 ID 不能为空");
            }
            if (line.quantity() <= 0) {
                throw new ReturnDomainException("退货数量必须为正整数");
            }
            result.merge(line.saleItemId(), line.quantity(), Integer::sum);
        }
        return result;
    }

    private String generateReturnNo(LocalDateTime now) {
        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 6)
                .toUpperCase(Locale.ROOT);
        return "R" + RETURN_NO_FORMATTER.format(now) + suffix;
    }
}
