package com.px.handler;

import com.px.common.Result;
import com.px.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 全局异常处理器。
 *
 * 项目约定所有接口返回值都是 {@code Result<T>}，所以 Service 层抛出的异常必须在这里统一包装，
 * 否则前端拿到的是 Spring 默认的 500 错误响应，读不到 {@code code / msg}。
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理可预期的业务异常，提示信息直接返回给前端。
     *
     * @param e 业务异常
     * @return 失败结果
     */
    @ExceptionHandler(BusinessException.class)
    public Result<Void> handleBusinessException(BusinessException e) {
        log.warn("业务异常：{}", e.getMessage());
        return Result.error(e.getMessage());
    }

    /**
     * 处理请求路径不存在。
     *
     * 不加这个处理的话，路径写错会被下面的兜底方法捕获，返回"系统繁忙"，
     * 让人误以为是服务端故障，其实只是接口地址不对。
     *
     * @param e 静态资源未找到异常
     * @return 失败结果，HTTP 状态码 404
     */
    @ResponseStatus(HttpStatus.NOT_FOUND)
    @ExceptionHandler(NoResourceFoundException.class)
    public Result<Void> handleNoResourceFound(NoResourceFoundException e) {
        log.warn("接口不存在：{} {}", e.getHttpMethod(), e.getResourcePath());
        return Result.error("接口不存在，请检查请求路径");
    }

    /**
     * 处理请求体缺失或 JSON 格式错误。
     *
     * @param e 消息不可读异常
     * @return 失败结果，HTTP 状态码 400
     */
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public Result<Void> handleMessageNotReadable(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败：{}", e.getMessage());
        return Result.error("请求参数格式错误");
    }

    /**
     * 处理路径参数或 query 参数类型不匹配，例如把 activityStatus 传成字母。
     *
     * @param e 参数类型不匹配异常
     * @return 失败结果，HTTP 状态码 400
     */
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public Result<Void> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        log.warn("参数类型不匹配：{}={}", e.getName(), e.getValue());
        return Result.error("参数 " + e.getName() + " 格式不正确");
    }

    /**
     * 处理上传文件超过容器限制（spring.servlet.multipart.max-file-size）。
     *
     * 超过 10MB 的请求在进入 Controller 之前就会被容器拒绝，Service 层的校验跑不到；
     * 不单独处理会落到兜底方法返回"系统繁忙"，用户看不出是文件太大。
     *
     * @param e 上传文件超限异常
     * @return 失败结果
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public Result<Void> handleMaxUploadSizeExceeded(MaxUploadSizeExceededException e) {
        log.warn("上传文件超过大小限制：{}", e.getMessage());
        return Result.error("文件不能超过 10MB");
    }

    /**
     * 兜底处理未预期的异常，避免把堆栈信息暴露给前端。
     *
     * @param e 异常
     * @return 失败结果
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleException(Exception e) {
        log.error("系统异常", e);
        return Result.error("系统繁忙，请稍后重试");
    }
}
