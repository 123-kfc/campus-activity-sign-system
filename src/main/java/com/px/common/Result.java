package com.px.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结果封装
 *
 * code：1 成功，0 及其它数字为失败；msg：提示信息；data：业务数据。
 */
@Data
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 成功编码 */
    public static final Integer CODE_SUCCESS = 1;

    /** 失败编码 */
    public static final Integer CODE_ERROR = 0;

    /** 编码：1 成功，0 和其它数字为失败 */
    private Integer code;

    /** 错误信息 */
    private String msg;

    /** 数据 */
    private T data;

    /** 成功，无返回数据 */
    public static <T> Result<T> success() {
        Result<T> result = new Result<>();
        result.code = CODE_SUCCESS;
        return result;
    }

    /** 成功，返回数据 */
    public static <T> Result<T> success(T object) {
        Result<T> result = new Result<>();
        result.code = CODE_SUCCESS;
        result.data = object;
        return result;
    }

    /** 成功，自定义提示 + 返回数据 */
    public static <T> Result<T> success(String msg, T object) {
        Result<T> result = new Result<>();
        result.code = CODE_SUCCESS;
        result.msg = msg;
        result.data = object;
        return result;
    }

    /** 失败，携带错误信息 */
    public static <T> Result<T> error(String msg) {
        Result<T> result = new Result<>();
        result.code = CODE_ERROR;
        result.msg = msg;
        return result;
    }
}
