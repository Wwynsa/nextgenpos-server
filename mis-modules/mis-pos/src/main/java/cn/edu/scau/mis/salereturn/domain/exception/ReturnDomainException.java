package cn.edu.scau.mis.salereturn.domain.exception;

import cn.edu.scau.mis.common.BusinessException;

public class ReturnDomainException extends BusinessException {

    public ReturnDomainException(String message) {
        super(400, message);
    }

    public ReturnDomainException(int code, String message) {
        super(code, message);
    }
}
