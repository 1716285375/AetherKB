package com.aetherkb.common.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 配置
 * 注意：此配置类需要在使用 Redis 的服务中通过 application.yml 配置 Redis 连接信息
 * 当配置了 spring.data.redis.host 等属性时，Spring Boot 会自动创建 RedisConnectionFactory Bean
 */
@Configuration
@ConditionalOnClass(RedisTemplate.class)
@ConditionalOnProperty(prefix = "spring.data.redis", name = "host")
public class RedisConfig {

    /**
     * 配置 RedisTemplate Bean
     * 
     * @param connectionFactory Redis 连接工厂（由 Spring Boot 自动配置，当配置了 Redis 连接信息时）
     * @return RedisTemplate 实例
     */
    @Bean
    @ConditionalOnMissingBean(name = "redisTemplate")
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);

        // ==================== Key 序列化器 ====================
        // 使用 StringRedisSerializer 序列化 key
        StringRedisSerializer stringSerializer = new StringRedisSerializer();
        template.setKeySerializer(stringSerializer);
        template.setHashKeySerializer(stringSerializer);

        // ==================== Value 序列化器 ====================
        // 使用 RedisSerializer.json() 序列化 value（Spring Data Redis 4.0+ 推荐方式）
        template.setValueSerializer(RedisSerializer.json());
        template.setHashValueSerializer(RedisSerializer.json());

        // 初始化模板
        template.afterPropertiesSet();

        return template;
    }
}
