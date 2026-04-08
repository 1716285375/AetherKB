package com.aetherkb.conversationservice;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Conversation Service 应用程序入口
 */
@SpringBootApplication
@EnableDiscoveryClient
@MapperScan("com.aetherkb.conversationservice.mapper")
public class ConversationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ConversationServiceApplication.class, args);
    }
}
