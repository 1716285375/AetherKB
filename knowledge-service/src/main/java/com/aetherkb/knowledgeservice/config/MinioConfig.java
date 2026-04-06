package com.aetherkb.knowledgeservice.config;

import io.minio.MinioClient;
import io.minio.MakeBucketArgs;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MinIO 配置类
 */
@Slf4j
@Configuration
public class MinioConfig {

    @Value("${minio.endpoint}")
    private String endpoint;

    @Value("${minio.access-key}")
    private String accessKey;

    @Value("${minio.secret-key}")
    private String secretKey;

    @Value("${minio.bucket-name}")
    private String bucketName;

    /**
     * 创建 MinIO 客户端
     */
    @Bean
    public MinioClient minioClient() {
        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey)
                .build();
    }

    /**
     * 初始化 Bucket
     */
    @PostConstruct
    public void initBucket() {
        try {
            MinioClient client = minioClient();
            
            // 检查 bucket 是否存在
            boolean found = client.bucketExists(
                    io.minio.BucketExistsArgs.builder()
                            .bucket(bucketName)
                            .build()
            );
            
            if (!found) {
                // 创建 bucket
                client.makeBucket(
                        MakeBucketArgs.builder()
                                .bucket(bucketName)
                                .build()
                );
                log.info("MinIO Bucket 创建成功: {}", bucketName);
            } else {
                log.info("MinIO Bucket 已存在: {}", bucketName);
            }
        } catch (Exception e) {
            log.error("MinIO Bucket 初始化失败", e);
            throw new RuntimeException("MinIO 初始化失败", e);
        }
    }
}
