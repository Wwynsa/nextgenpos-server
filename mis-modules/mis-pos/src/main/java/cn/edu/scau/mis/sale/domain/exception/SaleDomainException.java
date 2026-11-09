package cn.edu.scau.mis.sale.domain.exception;

import cn.edu.scau.mis.common.BusinessException;

public class SaleDomainException extends BusinessException {

    public SaleDomainException(String message) {
        super(400, message);
    }

    public SaleDomainException(int code, String message) {
        super(code, message);
    }
}
