package com.px.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 公开接口标记，标在 Controller 方法上表示"不登录也能访问"。
 *
 * 拦截器默认要求所有 /api/** 都带令牌，只有标了这个注解的方法允许匿名访问；
 * 如果请求里带了合法令牌，仍然会把用户写进 UserContext，所以公开接口也能拿到"当前登录用户"。
 *
 * 用注解而不是在拦截器里写路径白名单：{@code /api/activity/*} 这类通配会把
 * /api/activity/mine 这种需要登录的接口一起放行，注解按方法生效，不会误伤。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface PublicApi {
}
