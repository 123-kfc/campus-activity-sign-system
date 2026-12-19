package com.px.interceptor;

import com.px.annotation.PublicApi;
import com.px.annotation.RequireRole;
import com.px.common.UserContext;
import com.px.exception.BusinessException;
import com.px.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;

/**
 * 登录拦截器：校验 JWT、写入用户上下文、校验角色权限。

 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LoginInterceptor implements HandlerInterceptor {

    private static final String HEADER_NAME = "Authorization";

    private static final String TOKEN_PREFIX = "Bearer ";

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 只拦截 Controller 方法，静态资源和 404 交给 Spring 自己处理
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        // 1. 取令牌
        //HandlerMethod用来查询这个方法上有没有指定的注解
        boolean publicApi = handlerMethod.hasMethodAnnotation(PublicApi.class);
        String header = request.getHeader(HEADER_NAME);
        if (header == null || !header.startsWith(TOKEN_PREFIX)) {
            if (publicApi) {
                // 公开接口允许匿名访问，上下文保持为空
                return true;
            }
            throw new BusinessException("未登录或登录已失效，请先登录");
        }

        // 2. 校验签名与有效期
        Claims claims;
        try {
            claims = jwtUtil.parseToken(header.substring(TOKEN_PREFIX.length()));
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("令牌校验失败：{}", e.getMessage());
            if (publicApi) {
                // 公开接口上带了过期令牌，按未登录处理，不要影响正常浏览
                return true;
            }
            throw new BusinessException("登录已失效，请重新登录");
        }

        String userId = claims.getSubject();
        String username = claims.get(JwtUtil.CLAIM_USERNAME, String.class);
        String role = claims.get(JwtUtil.CLAIM_ROLE, String.class);

        // 3. 角色校验
        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null && Arrays.stream(requireRole.value()).noneMatch(r -> r.equals(role))) {
            log.warn("越权访问：username={}, role={}, uri={}", username, role, request.getRequestURI());
            throw new BusinessException("无权限执行该操作");
        }

        // 4. 全部通过后再写入上下文
        UserContext.set(new UserContext.LoginUser(Long.valueOf(userId), username, role));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        // 线程池复用线程，必须清理，否则下一个请求会读到上一个用户
        UserContext.clear();
    }
}
