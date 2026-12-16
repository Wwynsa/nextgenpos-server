package cn.edu.scau.mis.sale;

import cn.edu.scau.mis.sale.domain.exception.SaleDomainException;
import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.product.ProductSnapshot;
import cn.edu.scau.mis.sale.domain.sale.Payment;
import cn.edu.scau.mis.sale.domain.payment.PaymentMethod;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.sale.domain.sale.SaleStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SaleDomainTest {

    private final ProductSnapshot apple =
            new ProductSnapshot(1L, "苹果", Money.yuan(new BigDecimal("12.345")), 20, 1);
    private final ProductSnapshot water =
            new ProductSnapshot(2L, "矿泉水", Money.yuan(new BigDecimal("2.10")), 20, 1);

    @Test
    void moneyShouldNormalizeScaleAndSupportArithmeticAndEquality() {
        Money price = Money.yuan(new BigDecimal("12.345"));
        Money expected = Money.yuan(new BigDecimal("12.35"));

        assertEquals(expected, price);
        assertEquals(Money.yuan(new BigDecimal("24.70")), price.multiply(2));
        assertEquals(Money.yuan(new BigDecimal("14.45")), price.add(water.price()));
        assertEquals(Money.yuan(new BigDecimal("10.25")), price.subtract(water.price()));
        assertEquals("12.35", price.getAmount().toPlainString());
        assertEquals("CNY", price.getCurrency());
        assertThrows(SaleDomainException.class,
                () -> Money.yuan(new BigDecimal("-0.01")));
    }

    @Test
    void moneyWithDifferentPrecisionShouldCompareEqualButDifferentCurrencyShouldNot() {
        assertEquals(Money.yuan(new BigDecimal("10")), Money.yuan(new BigDecimal("10.00")));
        assertNotEquals(Money.yuan(BigDecimal.TEN), "10.00 CNY");
    }

    @Test
    void saleItemShouldCalculateSnapshotSubtotal() {
        SaleItem item = SaleItem.create(apple, 3);

        assertEquals(Money.yuan(new BigDecimal("37.05")), item.calculateSubTotal());
        assertEquals(Money.yuan(new BigDecimal("37.05")), item.getSubtotal());
        assertEquals("苹果", item.getProductName());
    }

    @Test
    void saleShouldCalculateTotalMergeSameSnapshotAndCompletePayment() {
        Sale sale = Sale.newSale("S-DOMAIN-001", LocalDateTime.now());
        sale.assignPersistenceId(10L);
        sale.addItem(SaleItem.create(apple, 2));
        sale.addItem(SaleItem.create(apple, 1));
        sale.addItem(SaleItem.create(water, 3));

        assertEquals(2, sale.getItems().size());
        assertEquals(Money.yuan(new BigDecimal("43.35")), sale.calculateTotal());
        assertEquals(SaleStatus.PENDING, sale.getStatus());

        sale.end();
        assertEquals(SaleStatus.ENDED, sale.getStatus());
        Payment payment = sale.makePayment(Money.yuan(new BigDecimal("50.00")));

        assertEquals(SaleStatus.PAID, sale.getStatus());
        assertEquals(Money.yuan(new BigDecimal("43.35")), payment.getAmount());
        assertEquals(Money.yuan(new BigDecimal("6.65")), payment.getChange());
        assertEquals(PaymentMethod.CASH, payment.getMethod());
        assertEquals("CASH-" + sale.getSaleNo(), payment.getPaymentNo());
        assertThrows(SaleDomainException.class, () -> sale.addItem(SaleItem.create(water, 1)));
        assertThrows(SaleDomainException.class, sale::end);
        assertThrows(SaleDomainException.class,
                () -> sale.makePayment(Money.yuan(new BigDecimal("50.00"))));
    }

    @Test
    void pendingSaleShouldRejectPaymentAndInsufficientCashShouldKeepEndedState() {
        Sale sale = Sale.newSale("S-DOMAIN-002", LocalDateTime.now());
        sale.assignPersistenceId(11L);
        sale.addItem(SaleItem.create(apple, 1));

        assertThrows(SaleDomainException.class,
                () -> sale.makePayment(Money.yuan(BigDecimal.TEN)));
        sale.end();
        assertThrows(SaleDomainException.class,
                () -> sale.makePayment(Money.yuan(new BigDecimal("10.00"))));
        assertEquals(SaleStatus.ENDED, sale.getStatus());
    }
}
