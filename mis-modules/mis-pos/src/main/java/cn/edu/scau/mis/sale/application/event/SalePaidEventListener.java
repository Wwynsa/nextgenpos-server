package cn.edu.scau.mis.sale.application.event;

import cn.edu.scau.mis.sale.domain.event.SalePaidEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Slf4j
@Component
public class SalePaidEventListener {

    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT,
            fallbackExecution = true
    )
    @CacheEvict(
            cacheNames = {
                    "dashboardCategorySales",
                    "dashboardYearlySales",
                    "dashboardMonthlyQuantity"
            },
            allEntries = true
    )
    public void onSalePaid(SalePaidEvent event) {
        log.info(
                "领域事件 SalePaidEvent: saleId={}, saleNo={}, amount={}, paidAt={}",
                event.saleId(),
                event.saleNo(),
                event.totalAmount(),
                event.paidAt()
        );
    }
}
