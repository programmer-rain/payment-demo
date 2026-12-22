/*
 * Copyright (c) 2026 Rain的Java大神之路
 */
package com.rain.paymentdemo.service;

import org.springframework.http.HttpStatus;

public class BusinessException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final String title;

    public BusinessException(HttpStatus status, String code, String title, String detail) {
        super(detail);
        this.status = status;
        this.code = code;
        this.title = title;
    }

    public HttpStatus getStatus() { return status; }
    public String getCode() { return code; }
    public String getTitle() { return title; }

    public static BusinessException notFound(String detail) {
        return new BusinessException(HttpStatus.NOT_FOUND, "NOT_FOUND", "资源不存在", detail);
    }

    public static BusinessException conflict(String code, String detail) {
        return new BusinessException(HttpStatus.CONFLICT, code, "业务状态冲突", detail);
    }

    public static BusinessException badRequest(String code, String detail) {
        return new BusinessException(HttpStatus.BAD_REQUEST, code, "请求参数错误", detail);
    }

    public static BusinessException unauthorized(String code, String detail) {
        return new BusinessException(HttpStatus.UNAUTHORIZED, code, "回调认证失败", detail);
    }
}
