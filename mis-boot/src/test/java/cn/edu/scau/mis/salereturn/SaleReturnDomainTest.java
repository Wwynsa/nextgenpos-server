package cn.edu.scau.mis.salereturn;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.salereturn.domain.SaleReturn;
import cn.edu.scau.mis.salereturn.domain.SaleReturnItem;
import cn.edu.scau.mis.salereturn.domain.exception.ReturnDomainException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SaleReturnDomainTest {

    @Test
    void shouldCalculateRefundFromOriginalPriceSnapshot() {
        SaleItem saleItem = SaleItem.restore(
                10L,
                20L,
                "测试商品",
                Money.yuan(new BigDecimal("12.34")),
                5,
                1,
                Money.yuan(new BigDecimal("61.70"))
        );

        SaleReturnItem first = SaleReturnItem.fromSaleItem(saleItem, 2);
        SaleReturn saleReturn = SaleReturn.create(
                "R-TEST-1",
                100L,
                List.of(first),
                "顾客退货",
                LocalDateTime.now()
        );

        assertEquals(Money.yuan(new BigDecimal("24.68")), first.getRefundSubtotal());
        assertEquals(Money.yuan(new BigDecimal("24.68")), saleReturn.getRefundAmount());
        assertEquals(4, saleItem.getReturnableQuantity());
    }

    @Test
    void shouldRejectQuantityBeyondReturnableAmount() {
        SaleItem saleItem = SaleItem.restore(
                10L,
                20L,
                "测试商品",
                Money.yuan(new BigDecimal("10.00")),
                2,
                1,
                Money.yuan(new BigDecimal("20.00"))
        );

        assertThrows(ReturnDomainException.class,
                () -> SaleReturnItem.fromSaleItem(saleItem, 2));
    }

    @Test
    void shouldRejectEmptyItemsAndBlankReason() {
        assertThrows(ReturnDomainException.class, () -> SaleReturn.create(
                "R-TEST-2",
                100L,
                List.of(),
                "原因",
                LocalDateTime.now()
        ));

        SaleReturnItem item = SaleReturnItem.restore(
                1L,
                10L,
                20L,
                "测试商品",
                Money.yuan(BigDecimal.TEN),
                1,
                Money.yuan(BigDecimal.TEN)
        );
        assertThrows(ReturnDomainException.class, () -> SaleReturn.create(
                "R-TEST-3",
                100L,
                List.of(item),
                " ",
                LocalDateTime.now()
        ));
    }
}
