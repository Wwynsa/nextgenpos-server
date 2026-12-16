package cn.edu.scau.mis.sale.domain.repository;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.pricing.PricingResult;

import java.util.Optional;

public interface SaleRepository {

    Sale create(Sale sale);

    Optional<Sale> findById(Long saleId);

    void updatePending(Sale sale);

    boolean endIfPending(Long saleId, Money total);

    boolean applyPricingIfEnded(Long saleId, PricingResult pricing);

    boolean markPaidIfEnded(Long saleId);

    PageResult<Sale> findUnpaid(UnpaidSaleQuery query);
}
