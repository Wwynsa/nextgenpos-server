package cn.edu.scau.mis.service.impl;

import cn.edu.scau.mis.common.BusinessException;
import cn.edu.scau.mis.dto.CreateSaleDTO;
import cn.edu.scau.mis.dto.CreateSaleItemDTO;
import cn.edu.scau.mis.dto.SaleItemVO;
import cn.edu.scau.mis.dto.SaleVO;
import cn.edu.scau.mis.entity.Payment;
import cn.edu.scau.mis.entity.Product;
import cn.edu.scau.mis.entity.Sale;
import cn.edu.scau.mis.entity.SaleItem;
import cn.edu.scau.mis.mapper.PaymentMapper;
import cn.edu.scau.mis.mapper.ProductMapper;
import cn.edu.scau.mis.mapper.SaleItemMapper;
import cn.edu.scau.mis.mapper.SaleMapper;
import cn.edu.scau.mis.service.SaleService;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SaleServiceImpl implements SaleService {

    private static final String STATUS_PAID = "PAID";
    private static final String METHOD_CASH = "CASH";
    private static final int MONEY_SCALE = 2;
    private static final DateTimeFormatter SALE_NO_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final SaleMapper saleMapper;
    private final SaleItemMapper saleItemMapper;
    private final PaymentMapper paymentMapper;
    private final ProductMapper productMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SaleVO createSale(CreateSaleDTO dto) {
        validateRequest(dto);

        List<CreateSaleItemDTO> requestItems = dto.getItems();
        List<Long> productIds = requestItems.stream()
                .map(CreateSaleItemDTO::getProductId)
                .distinct()
                .toList();
        Map<Long, Product> products = productMapper.selectBatchIds(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        BigDecimal totalAmount = BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
        List<SaleItem> saleItems = new ArrayList<>(requestItems.size());
        for (CreateSaleItemDTO requestItem : requestItems) {
            Product product = products.get(requestItem.getProductId());
            if (product == null) {
                throw new BusinessException(400, "商品不存在: " + requestItem.getProductId());
            }

            BigDecimal price = money(product.getPrice());
            BigDecimal subtotal = money(price.multiply(BigDecimal.valueOf(requestItem.getQuantity())));
            totalAmount = money(totalAmount.add(subtotal));

            SaleItem saleItem = new SaleItem();
            saleItem.setProductId(product.getId());
            saleItem.setProductName(product.getName());
            saleItem.setPrice(price);
            saleItem.setQuantity(requestItem.getQuantity());
            saleItem.setSubtotal(subtotal);
            saleItems.add(saleItem);
        }

        BigDecimal cashTendered = money(dto.getCashTendered());
        if (cashTendered.compareTo(totalAmount) < 0) {
            throw new BusinessException(400,
                    "实收金额不足：应付 " + totalAmount + " 元，实收 " + cashTendered + " 元");
        }
        BigDecimal changeAmount = money(cashTendered.subtract(totalAmount));
        LocalDateTime now = LocalDateTime.now();

        Sale sale = new Sale();
        sale.setSaleNo(generateSaleNo(now));
        sale.setTotalAmount(totalAmount);
        sale.setStatus(STATUS_PAID);
        sale.setCreatedAt(now);
        if (saleMapper.insert(sale) != 1) {
            throw new BusinessException(500, "销售单保存失败");
        }

        saleItems.forEach(item -> item.setSaleId(sale.getId()));
        if (saleItemMapper.insertBatch(saleItems) != saleItems.size()) {
            throw new BusinessException(500, "销售明细保存失败");
        }

        Payment payment = new Payment();
        payment.setSaleId(sale.getId());
        payment.setMethod(METHOD_CASH);
        payment.setAmount(totalAmount);
        payment.setTendered(cashTendered);
        payment.setChangeAmount(changeAmount);
        payment.setCreatedAt(now);
        if (paymentMapper.insert(payment) != 1) {
            throw new BusinessException(500, "支付记录保存失败");
        }

        // 每件商品使用条件 UPDATE 原子扣库存；任一失败都会触发整个事务回滚。
        for (SaleItem item : saleItems) {
            if (productMapper.deductStock(item.getProductId(), item.getQuantity()) != 1) {
                throw new BusinessException(409, "商品库存不足: " + item.getProductName());
            }
        }

        return toVO(sale, saleItems, payment);
    }

    @Override
    @Transactional(readOnly = true)
    public SaleVO getById(Long id) {
        Sale sale = saleMapper.selectById(id);
        if (sale == null) {
            throw new BusinessException(404, "销售单不存在: " + id);
        }
        List<SaleItem> items = saleItemMapper.selectList(Wrappers.lambdaQuery(SaleItem.class)
                .eq(SaleItem::getSaleId, id)
                .orderByAsc(SaleItem::getId));
        Payment payment = paymentMapper.selectOne(Wrappers.lambdaQuery(Payment.class)
                .eq(Payment::getSaleId, id));
        if (payment == null) {
            throw new BusinessException(500, "销售单支付记录不存在: " + id);
        }
        return toVO(sale, items, payment);
    }

    private void validateRequest(CreateSaleDTO dto) {
        if (dto == null || dto.getItems() == null || dto.getItems().isEmpty()) {
            throw new BusinessException(400, "购物清单不能为空");
        }
        if (dto.getCashTendered() == null) {
            throw new BusinessException(400, "实收金额不能为空");
        }
        if (dto.getCashTendered().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(400, "实收金额不能为负数");
        }
        for (CreateSaleItemDTO item : dto.getItems()) {
            if (item == null || item.getProductId() == null) {
                throw new BusinessException(400, "商品ID不能为空");
            }
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BusinessException(400, "购买数量必须为正整数");
            }
        }
    }

    private SaleVO toVO(Sale sale, List<SaleItem> saleItems, Payment payment) {
        SaleVO vo = new SaleVO();
        vo.setSaleId(sale.getId());
        vo.setSaleNo(sale.getSaleNo());
        vo.setStatus(sale.getStatus());
        vo.setTotalAmount(sale.getTotalAmount());
        vo.setCashTendered(payment.getTendered());
        vo.setChangeAmount(payment.getChangeAmount());
        vo.setPaymentMethod(payment.getMethod());
        vo.setCreatedAt(sale.getCreatedAt());
        vo.setItems(saleItems.stream().map(item -> {
            SaleItemVO itemVO = new SaleItemVO();
            itemVO.setProductId(item.getProductId());
            itemVO.setProductName(item.getProductName());
            itemVO.setPrice(item.getPrice());
            itemVO.setQuantity(item.getQuantity());
            itemVO.setSubtotal(item.getSubtotal());
            return itemVO;
        }).toList());
        return vo;
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private String generateSaleNo(LocalDateTime now) {
        String randomSuffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 6)
                .toUpperCase(Locale.ROOT);
        return "S" + SALE_NO_FORMATTER.format(now) + randomSuffix;
    }
}
