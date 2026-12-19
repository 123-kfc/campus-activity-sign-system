package com.px.interceptor;

import com.px.annotation.RateLimit;
import com.px.common.UserContext;
import com.px.exception.BusinessException;
import com.px.utils.IpUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Collections;
import java.util.UUID;

/**
 * 接口限流拦截器。
 *
 * 只对标注了 {@link RateLimit} 的方法生效，计数存在 Redis 里（滑动窗口），
 * 超过阈值直接抛业务异常，请求不会进入 Controller，也就不会碰数据库。
 *
 * 执行顺序必须排在 LoginInterceptor 之后，否则拿不到当前登录用户，只能按 IP 限流。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitInterceptor implements HandlerInterceptor {

    /** key 前缀，方便在 redis-cli 里按 pattern 查看和清理 */
    private static final String KEY_PREFIX = "rate:";

    private final StringRedisTemplate stringRedisTemplate;

    private final DefaultRedisScript<Long> slidingWindowScript;

    /**
     * 限流总开关，压测对比时用。
     *
     * 关掉之后所有 @RateLimit 都不生效，用来测"没有限流时系统的极限"；
     * 打开则测"限流后的保护效果"。默认开启，生产环境不要关。
     */
    @Value("${rate-limit.enabled:true}")
    private boolean enabled;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!enabled) {
            return true;
        }
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }
        RateLimit rateLimit = handlerMethod.getMethodAnnotation(RateLimit.class);
        if (rateLimit == null) {
            return true;
        }

        String key = buildKey(handlerMethod, rateLimit, request);
        long now = System.currentTimeMillis();

        try {
            Long allowed = stringRedisTemplate.execute(
                    slidingWindowScript,
                    Collections.singletonList(key),
                    String.valueOf(rateLimit.permits()),
                    String.valueOf(rateLimit.seconds() * 1000),
                    String.valueOf(now),
                    // member 必须唯一，否则同一毫秒的两次请求会被当成同一条记录，少算次数
                    now + "-" + UUID.randomUUID());

            if (allowed == null || allowed == 0L) {
                log.warn("触发限流：key={}，限制 {}/{} 秒", key, rateLimit.permits(), rateLimit.seconds());
                throw new BusinessException("操作过于频繁，请稍后再试");
            }
            return true;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            // Redis 不可用时降级放行：限流是保护措施，不能变成新的故障点
            log.error("限流判断异常，本次请求放行：key={}", key, e);
            return true;
        }
    }

    /**
     * 拼限流 key：rate:方法名:维度。
     *
     * 维度优先取登录用户，未登录（或注解指定 IP）时按客户端 IP。
     * 不能所有接口共用一个 key，否则一个用户刷爆了别人也被挡住。
     *
     * @param handlerMethod 当前处理方法
     * @param rateLimit     限流注解
     * @param request       当前请求
     * @return Redis key
     */
    private String buildKey(HandlerMethod handlerMethod, RateLimit rateLimit, HttpServletRequest request) {
        Long userId = UserContext.getUserId();
        String who;
        if (rateLimit.dimension() == RateLimit.Dimension.IP || userId == null) {
            who = "ip:" + IpUtils.getIp(request);
        } else {
            who = "u:" + userId;
        }
        return KEY_PREFIX + handlerMethod.getMethod().getName() + ":" + who;
    }
}
