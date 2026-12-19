package com.px.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 接口限流标记，标在 Controller 方法上表示"这个接口要限流"。
 *
 * 计数存在 Redis 里，用滑动窗口算法（见 resources/lua/sliding_window.lua），
 * 由 RateLimitInterceptor 统一拦截，不进入 Controller 就返回错误。
 *
 * 用法：
 * <pre>
 *     &#64;RateLimit(permits = 5, seconds = 60)   // 同一用户在任意 60 秒内最多 5 次
 *     &#64;PostMapping
 *     public Result&lt;Void&gt; signActivity(...) { ... }
 * </pre>
 *
 * 和 &#64;RequireRole、&#64;PublicApi 一样只作用于方法，不作用于类。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface RateLimit {

    /**
     * 窗口内允许的请求次数。
     *
     * @return 允许次数
     */
    long permits() default 10;

    /**
     * 窗口长度，单位秒。窗口随请求滑动，不是按整分整秒清零。
     *
     * @return 窗口秒数
     */
    long seconds() default 60;

    /**
     * 限流对象的维度。
     *
     * 默认按用户（未登录按 IP）；对没有任何身份的公开接口可以改成 IP，避免所有匿名用户共用一个桶。
     *
     * @return 维度
     */
    Dimension dimension() default Dimension.USER;

    /**
     * 限流维度。
     */
    enum Dimension {
        /** 已登录按 userId，未登录退回 IP */
        USER,
        /** 一律按客户端 IP */
        IP
    }
}
