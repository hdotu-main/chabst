package com.dongd.oms.service;

/**
 * 运费计算/模板校验业务异常
 */
public class FreightException extends RuntimeException {

    public FreightException(String message) {
        super(message);
    }
}
