package cn.edu.scau.mis.salereturn;

import cn.edu.scau.mis.sale.domain.money.Money;
import cn.edu.scau.mis.sale.domain.repository.SaleRepository;
import cn.edu.scau.mis.sale.domain.sale.Sale;
import cn.edu.scau.mis.sale.domain.sale.SaleItem;
import cn.edu.scau.mis.sale.domain.sale.SaleStatus;
import cn.edu.scau.mis.salereturn.application.command.CreateSaleReturnCommand;
import cn.edu.scau.mis.salereturn.application.command.ReturnRequestLine;
import cn.edu.scau.mis.salereturn.application.service.SaleReturnAppService;
import cn.edu.scau.mis.salereturn.domain.exception.ReturnDomainException;
import cn.edu.scau.mis.salereturn.domain.repository.ReturnInventoryRepository;
import cn.edu.scau.mis.salereturn.domain.repository.SaleRefundRepository;
import cn.edu.scau.mis.salereturn.domain.repository.SaleReturnRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SaleReturnServiceTest {

    @Mock
    private SaleRepository saleRepository;
    @Mock
    private SaleReturnRepository saleReturnRepository;
    @Mock
    private SaleRefundRepository saleRefundRepository;
    @Mock
    private ReturnInventoryRepository returnInventoryRepository;
    @InjectMocks
    private SaleReturnAppService service;

    @Test
    void shouldRejectUnpaidOrder() {
        Sale pending = Sale.restore(
                1L,
                "S-PENDING",
                List.of(),
                Money.zero(),
                SaleStatus.PENDING,
                LocalDateTime.now()
        );
        when(saleRepository.findById(1L)).thenReturn(Optional.of(pending));

        ReturnDomainException exception = assertThrows(
                ReturnDomainException.class,
                () -> service.createReturn(new CreateSaleReturnCommand(
                        1L,
                        "测试",
                        List.of(new ReturnRequestLine(1L, 1))
                ))
        );

        assertEquals("只有已支付订单可以退货", exception.getMessage());
    }

    @Test
    void shouldRejectSaleItemThatDoesNotBelongToSale() {
        SaleItem item = SaleItem.restore(
                10L,
                20L,
                "测试商品",
                Money.yuan(BigDecimal.TEN),
                2,
                0,
                Money.yuan(new BigDecimal("20.00"))
        );
        Sale paid = Sale.restore(
                1L,
                "S-PAID",
                List.of(item),
                Money.yuan(new BigDecimal("20.00")),
                SaleStatus.PAID,
                LocalDateTime.now()
        );
        when(saleRepository.findById(1L)).thenReturn(Optional.of(paid));

        assertThrows(ReturnDomainException.class,
                () -> service.createReturn(new CreateSaleReturnCommand(
                        1L,
                        "测试",
                        List.of(new ReturnRequestLine(999L, 1))
                )));
    }
}
