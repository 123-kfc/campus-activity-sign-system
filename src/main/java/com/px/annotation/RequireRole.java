package com.px.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 角色权限注解，标在 Controller 方法或类上，由登录拦截器统一校验。
 *
 * 用法示例：
 * <pre>
 *     &#64;RequireRole(User.ROLE_PUBLISHER)
 *     &#64;PostMapping("/save")
 *     public Result&lt;Void&gt; save(...) { ... }
 *
 *     // 多个角色之间是"或"的关系
 *     &#64;RequireRole({User.ROLE_PUBLISHER, User.ROLE_ADMIN})
 * </pre>
 *
 * 方法上的注解优先于类上的注解；不标该注解的接口只要求登录，不限制角色。
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    /**
     * 允许访问的角色值，取值来自 User 的 ROLE_* 常量。
     *
     * @return 角色值数组
     */
    String[] value();
}
