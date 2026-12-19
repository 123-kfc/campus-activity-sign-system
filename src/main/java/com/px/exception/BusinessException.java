package com.px.exception;

/**
 * 业务异常。
 *
 * 用于表达「参数不合法」「账号已存在」这类可预期的业务失败，
 * 由 {@link com.px.handler.GlobalExceptionHandler} 统一转成 {@code Result.error(msg)} 返回给前端。
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * 构造业务异常。
     *
     * @param message 直接展示给用户的提示信息
     */
    public BusinessException(String message) {
        super(message);
    }
}
