package cn.edu.scau.mis.salereturn.application.command;

import java.util.List;

public record CreateSaleReturnCommand(
        Long saleId,
        String reason,
        List<ReturnRequestLine> items
) {
}
