package com.aetherkb.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.time.ZoneId;
import java.util.TimeZone;

/**
 * Jackson 序列化配置
 */
@Configuration
public class JacksonConfig {

    /**
     * 配置 ObjectMapper Bean
     */
    @Bean
    @Primary
    @ConditionalOnMissingBean(ObjectMapper.class)
    public ObjectMapper objectMapper() {
        // 使用 JsonMapper.Builder 模式
        return JsonMapper.builder()
                // ==================== 时间处理配置 ====================
                // 注册 JavaTimeModule，支持 Java8 日期时间 API
                .addModule(new JavaTimeModule())
                
                // ==================== 序列化配置 ====================
                // 禁用将日期写为时间戳的功能（使用 ISO-8601 格式）
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                
                // 忽略空值对象的序列化（不输出 null 字段）
                // .serializationInclusion(JsonInclude.Include.NON_NULL)
                
                // ==================== 反序列化配置 ====================
                // 忽略未知属性（防止前端传多余字段时报错）
                .configure(
                    com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, 
                    false
                )
                
                // 允许接受空的 JSON 字符串作为 null
                .configure(
                    com.fasterxml.jackson.databind.DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT, 
                    true
                )
                
                // 设置时区
                .defaultTimeZone(TimeZone.getTimeZone("Asia/Shanghai"))
                
                // 构建并返回 ObjectMapper
                .build();
    }
}
