package com.px.config;

import com.px.interceptor.LoginInterceptor;
import com.px.interceptor.RateLimitInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置，注册登录拦截器和限流拦截器。
 *
 * 拦截所有 /api/** 接口，公开接口由 {@code @PublicApi} 声明，需要限流的接口由 {@code @RateLimit} 声明，
 * 以后新增的接口默认都需要登录，符合"最小开放"原则。
 */
@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final LoginInterceptor loginInterceptor;

    private final RateLimitInterceptor rateLimitInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 不再用路径白名单：公开接口由 @PublicApi 注解声明，按方法生效。
        // 原因是 /api/activity/{id} 这种带路径变量的公开接口，用路径通配会把
        // /api/activity/mine 一并放行，容易漏掉鉴权。
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/api/**")
                .order(0);

        // 限流必须排在登录之后：要靠 UserContext 里的 userId 区分"谁"，否则只能按 IP 限
        registry.addInterceptor(rateLimitInterceptor)
                .addPathPatterns("/api/**")
                .order(1);
    }
}
