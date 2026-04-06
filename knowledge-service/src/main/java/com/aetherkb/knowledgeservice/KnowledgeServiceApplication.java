package com.aetherkb.knowledgeservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Knowledge Service 启动类
 * 负责知识库管理、文档上传、解析和向量化
 */
@SpringBootApplication
@EnableDiscoveryClient
public class KnowledgeServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(KnowledgeServiceApplication.class, args);
    }
}
