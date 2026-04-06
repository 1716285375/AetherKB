package com.aetherkb.knowledgeservice.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * RabbitMQ 配置类
 */
@Configuration
public class RabbitMQConfig {

    /**
     * 主交换机
     */
    public static final String DOC_EXCHANGE = "doc.exchange";

    /**
     * 解析队列
     */
    public static final String DOC_PARSE_QUEUE = "doc.parse.queue";

    /**
     * 路由键
     */
    public static final String DOC_PARSE_ROUTING_KEY = "doc.parse";

    /**
     * 死信交换机
     */
    public static final String DOC_DLX_EXCHANGE = "doc.dlx.exchange";

    /**
     * 死信队列
     */
    public static final String DOC_DLQ_QUEUE = "doc.dlq.queue";

    /**
     * 创建主交换机
     */
    @Bean
    public DirectExchange docExchange() {
        return new DirectExchange(DOC_EXCHANGE);
    }

    /**
     * 创建死信交换机
     */
    @Bean
    public DirectExchange docDlxExchange() {
        return new DirectExchange(DOC_DLX_EXCHANGE);
    }

    /**
     * 创建解析队列（带死信配置）
     */
    @Bean
    public Queue docParseQueue() {
        Map<String, Object> args = new HashMap<>();
        // 死信交换机
        args.put("x-dead-letter-exchange", DOC_DLX_EXCHANGE);
        // 死信路由键
        args.put("x-dead-letter-routing-key", DOC_PARSE_ROUTING_KEY);
        // TTL：5分钟
        args.put("x-message-ttl", 5 * 60 * 1000);
        return new Queue(DOC_PARSE_QUEUE, true, false, false, args);
    }

    /**
     * 创建死信队列
     */
    @Bean
    public Queue docDlqQueue() {
        return new Queue(DOC_DLQ_QUEUE, true);
    }

    /**
     * 绑定解析队列到主交换机
     */
    @Bean
    public Binding docParseBinding() {
        return BindingBuilder.bind(docParseQueue())
                .to(docExchange())
                .with(DOC_PARSE_ROUTING_KEY);
    }

    /**
     * 绑定死信队列到死信交换机
     */
    @Bean
    public Binding docDlqBinding() {
        return BindingBuilder.bind(docDlqQueue())
                .to(docDlxExchange())
                .with(DOC_PARSE_ROUTING_KEY);
    }
}
