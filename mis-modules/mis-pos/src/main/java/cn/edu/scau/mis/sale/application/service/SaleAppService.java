package cn.edu.scau.mis.sale.application.service;

import cn.edu.scau.mis.sale.application.payment.PaymentAdapterRegistry;
import cn.edu.scau.mis.sale.application.payment.PaymentAttempt;
import cn.edu.scau.mis.sale.application.payment.PaymentCommand;
import cn.edu.scau.mis.sale.application.pricing.PricingStrategyCatalog;
import cn.edu.scau.mis.sale.application.result.SaleDetail;
import cn.edu.scau.mis.sale.application.result.PaymentFlowDetail;
import cn.edu.scau.mis.sale.domain.event.DomainEventPublisher;
import cn.edu.scau.mis.sale.domain.event.SalePaidEvent;
import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import cn.edu.scau.mis.sale.domain.pricing.PricingResult;
import cn.edu.scau.mis.sale.domain.product.InventoryRepository;
import cn.edu.scau.mis.sale.domain.product.ProductCatalogRepository;
import cn.edu.scau.mis.sale.domain.product.ProductSnapshot;
import cn.edu.scau.mis.sale.domain.repository.PageResult;
import cn.edu.scau.mis.sale.domain.repository.PaymentRepository;
import cn.edu.scau.mis.sale.domain.repository.SaleRepository;
import cn.edu.scau.mis.sale.domain.repository.UnpaidSaleQuery;
import cn.edu.scau.mis.sale.domain.sale.Payment;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.sale.domain.sale.SaleStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SaleAppService {

    private static final DateTimeFormatter SALE_NO_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final SaleRepository saleRepository;
    private final PaymentRepository paymentRepository;
    private final ProductCatalogRepository productCatalogRepository;
    private final InventoryRepository inventoryRepository;
    private final DomainEventPublisher domainEventPublisher;
    private final PaymentAdapterRegistry paymentAdapterRegistry;
    private final PricingStrategyCatalog pricingStrategyCatalog;

    @Transactional(rollbackFor = Exception.class)
    public SaleDetail makeNewSale() {
        LocalDateTime now = LocalDateTime.now();
        Sale sale = Sale.newSale(generateSaleNo(now), now);
        return new SaleDetail(saleRepository.create(sale), null);
    }

    @Transactional(rollbackFor = Exception.class)
    public SaleDetail enterItem(Long saleId, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new SaleDomainException("购买数量必须为正整数");
        }
        Sale sale = requireSale(saleId);
        ProductSnapshot product = productCatalogRepository.findById(productId)
                .orElseThrow(() -> new SaleDomainException("商品不存在: " + productId));
        if (!product.isAvailable()) {
            throw new SaleDomainException("商品已下架: " + product.productName());
        }
        sale.addItem(SaleItem.create(product, quantity));
        saleRepository.updatePending(sale);
        return new SaleDetail(sale, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public SaleDetail endSale(Long saleId) {
        Sale sale = requireSale(saleId);
        sale.end();
        if (!saleRepository.endIfPending(saleId, sale.getTotal())) {
            throw new SaleDomainException(409, "订单状态不允许结束，请刷新后重试");
        }
        return new SaleDetail(sale, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public SaleDetail makePayment(Long saleId, BigDecimal cashTendered) {
        return makePayment(saleId, PaymentMethod.CASH, cashTendered, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public SaleDetail makePayment(
            Long saleId,
            PaymentMethod method,
            BigDecimal cashTendered
    ) {
        return makePayment(saleId, method, cashTendered, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public SaleDetail makePayment(
            Long saleId,
            PaymentMethod method,
            BigDecimal cashTendered,
            String pricingStrategyCode
    ) {
        Sale sale = requireSale(saleId);
        sale.ensurePayable();
        applyPricing(sale, pricingStrategyCode);
        PaymentCommand command = paymentCommand(sale, method, cashTendered);
        PaymentAttempt attempt = paymentAdapterRegistry.start(command);
        if (!attempt.succeeded()) {
            throw new SaleDomainException(409, "该支付方式需要先创建支付订单");
        }
        return completePayment(sale, attempt);
    }

    @Transactional(rollbackFor = Exception.class)
    public PaymentFlowDetail startMobilePayment(Long saleId, PaymentMethod method) {
        return startMobilePayment(saleId, method, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public PaymentFlowDetail startMobilePayment(
            Long saleId,
            PaymentMethod method,
            String pricingStrategyCode
    ) {
        Sale sale = requireSale(saleId);
        sale.ensurePayable();
        applyPricing(sale, pricingStrategyCode);
        PaymentCommand command = paymentCommand(sale, method, null);
        PaymentAttempt attempt = paymentAdapterRegistry.start(command);
        SaleDetail saleDetail = attempt.succeeded()
                ? completePayment(sale, attempt)
                : new SaleDetail(sale, null);
        return new PaymentFlowDetail(saleDetail, attempt);
    }

    @Transactional(rollbackFor = Exception.class)
    public SaleDetail confirmMobilePayment(Long saleId, PaymentMethod method) {
        return confirmMobilePayment(saleId, method, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public SaleDetail confirmMobilePayment(
            Long saleId,
            PaymentMethod method,
            String pricingStrategyCode
    ) {
        Sale sale = requireSale(saleId);
        sale.ensurePayable();
        validatePricingForConfirmation(sale, pricingStrategyCode);
        PaymentCommand command = paymentCommand(sale, method, null);
        PaymentAttempt attempt = paymentAdapterRegistry.confirm(command);
        if (!attempt.succeeded()) {
            throw new SaleDomainException(409, "支付渠道尚未确认成功");
        }
        return completePayment(sale, attempt);
    }

    private SaleDetail completePayment(Sale sale, PaymentAttempt attempt) {
        Payment payment = Payment.completed(
                sale.getId(),
                attempt.method(),
                attempt.amount(),
                attempt.tendered(),
                attempt.change(),
                attempt.paymentNo(),
                attempt.channelTradeNo(),
                attempt.paidAt()
        );
        sale.completePayment(payment);
        // 条件更新是并发防重的唯一数据库裁决点，必须早于扣库存和支付流水写入。
        if (!saleRepository.markPaidIfEnded(sale.getId())) {
            throw new SaleDomainException(409, "订单状态不允许支付");
        }
        for (SaleItem item : sale.getItems()) {
            if (!inventoryRepository.deductStock(item.getProductId(), item.getQuantity())) {
                throw new SaleDomainException(409, "商品库存不足: " + item.getProductName());
            }
        }
        paymentRepository.save(payment);
        domainEventPublisher.publish(new SalePaidEvent(
                sale.getId(),
                sale.getSaleNo(),
                sale.getTotal(),
                payment.getPaidAt()
        ));
        return new SaleDetail(sale, payment);
    }

    @Transactional(readOnly = true)
    public List<PricingResult> getPricingOptions(Long saleId) {
        Sale sale = requireSale(saleId);
        sale.ensurePayable();
        return pricingStrategyCatalog.options(sale.getOriginalTotal(), LocalDateTime.now());
    }

    private void applyPricing(Sale sale, String strategyCode) {
        PricingResult result = pricingStrategyCatalog.resolve(
                strategyCode,
                sale.getOriginalTotal(),
                LocalDateTime.now()
        );
        sale.applyPricing(result);
        if (!saleRepository.applyPricingIfEnded(sale.getId(), result)) {
            throw new SaleDomainException(409, "订单状态已变化，不能应用优惠");
        }
    }

    private void validatePricingForConfirmation(Sale sale, String requestedCode) {
        String code = requestedCode == null || requestedCode.isBlank()
                ? sale.getPricing().strategyCode()
                : requestedCode;
        if (!code.equals(sale.getPricing().strategyCode())) {
            throw new SaleDomainException(409, "支付订单创建后不能更换优惠策略");
        }
        PricingResult latest = pricingStrategyCatalog.resolve(
                code,
                sale.getOriginalTotal(),
                LocalDateTime.now()
        );
        if (latest.finalAmount().compareTo(sale.getTotal()) != 0) {
            throw new SaleDomainException(409, "优惠活动状态已变化，请取消后重新选择优惠");
        }
    }

    private PaymentCommand paymentCommand(
            Sale sale,
            PaymentMethod method,
            BigDecimal cashTendered
    ) {
        Money tendered = cashTendered == null ? null : Money.yuan(cashTendered);
        return new PaymentCommand(
                sale.getId(),
                sale.getSaleNo(),
                sale.getTotal(),
                method,
                tendered
        );
    }

    @Transactional(readOnly = true)
    public SaleDetail getById(Long saleId) {
        Sale sale = requireSale(saleId);
        return new SaleDetail(sale, paymentRepository.findBySaleId(saleId).orElse(null));
    }

    @Transactional(readOnly = true)
    public PageResult<Sale> findUnpaid(
            SaleStatus status,
            String keyword,
            long pageNum,
            long pageSize
    ) {
        return saleRepository.findUnpaid(new UnpaidSaleQuery(status, keyword, pageNum, pageSize));
    }

    private Sale requireSale(Long saleId) {
        return saleRepository.findById(saleId)
                .orElseThrow(() -> new SaleDomainException(404, "销售单不存在: " + saleId));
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
