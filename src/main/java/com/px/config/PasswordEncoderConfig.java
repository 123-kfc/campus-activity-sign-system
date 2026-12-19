package com.px.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 密码加密相关配置。

 * 注册时用 encode 加密入库，登录时用 matches 比对明文。
 */
@Configuration
public class PasswordEncoderConfig {

    /**
     * 密码编码器，BCrypt 每次加密都会生成随机盐，同一明文多次加密结果不同。
     *
     * @return 密码编码器
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
