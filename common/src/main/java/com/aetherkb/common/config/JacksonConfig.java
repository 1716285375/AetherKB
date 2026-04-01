package com.aetherkb.common.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.text.SimpleDateFormat;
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
        ObjectMapper mapper = new ObjectMapper();

        // ==================== 时间处理配置 ====================
        // 注册 JavaTimeModule，支持 Java8 日期时间 API
        mapper.registerModule(new JavaTimeModule());
        
        // 设置日期格式
        mapper.setDateFormat(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss"));
        
        // 设置时区
        mapper.setTimeZone(TimeZone.getTimeZone("Asia/Shanghai"));
        
        // 禁用将日期写为时间戳的功能
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // ==================== 序列化配置 ====================
        // 忽略空值对象的序列化（不输出 null 字段）
        mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        
        // 忽略空数组的序列化
        // mapper.setSerializationInclusion(JsonInclude.Include.NON_EMPTY);

        // ==================== 反序列化配置 ====================
        // 忽略未知属性（防止前端传多余字段时报错）
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        
        // 允许接受空的 JSON 字符串作为 null
        mapper.configure(DeserializationFeature.ACCEPT_EMPTY_STRING_AS_NULL_OBJECT, true);

        return mapper;
    }
}
