package com.px.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.script.DefaultRedisScript;

/**
 * Redis 相关配置。
 *
 * 限流只需要字符串读写，直接用 Spring Boot 自动装配的 {@code StringRedisTemplate}，
 * 不自己再定义一个 RedisTemplate：它的 bean 名是 stringRedisTemplate，
 * 和自动配置的 StringRedisTemplate 重名会导致启动失败。
 */
@Configuration
public class RedisConfig {

    /**
     * 滑动窗口限流的 Lua 脚本。
     *
     * 从 classpath 加载，脚本内容见 resources/lua/sliding_window.lua。
     * 返回值：1 放行，0 拒绝。
     *
     * @return 脚本对象
     */
    @Bean
    public DefaultRedisScript<Long> slidingWindowScript() {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>();
        script.setLocation(new ClassPathResource("lua/sliding_window.lua"));
        script.setResultType(Long.class);
        return script;
    }
}
