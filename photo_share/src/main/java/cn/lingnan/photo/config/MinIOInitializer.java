package cn.lingnan.photo.config;

import cn.lingnan.photo.util.MinIOUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * MinIO初始化类
 * 应用启动时自动创建必要的存储桶
 */
@Slf4j
@Component
public class MinIOInitializer implements CommandLineRunner {

    @Autowired
    private MinIOConfig minIOConfig;

    @Autowired
    private MinIOUtil minIOUtil;

    @Override
    public void run(String... args) {
        try {
            log.info("开始初始化MinIO存储桶...");
            
            // 创建图片存储桶
            minIOUtil.ensureBucketExists(minIOConfig.getImageBucket());
            log.info("图片存储桶初始化完成: {}", minIOConfig.getImageBucket());
            
            // 创建缩略图存储桶
            minIOUtil.ensureBucketExists(minIOConfig.getThumbBucket());
            log.info("缩略图存储桶初始化完成: {}", minIOConfig.getThumbBucket());
            
            // 创建默认存储桶（如果需要）
            if (minIOConfig.getBucketName() != null && !minIOConfig.getBucketName().isEmpty()) {
                minIOUtil.ensureBucketExists(minIOConfig.getBucketName());
                log.info("默认存储桶初始化完成: {}", minIOConfig.getBucketName());
            }
            
            log.info("MinIO存储桶初始化完成");
        } catch (Exception e) {
            log.error("MinIO存储桶初始化失败", e);
        }
    }
}

