package com.pet.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 应用级 Bean 配置。
 *
 * <p>密码使用 BCrypt 慢哈希存储：自带随机盐、同一密码每次密文不同，
 * 校验时用 matches(明文, 密文) 自动解析盐值。
 */
@Configuration
public class AppConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
