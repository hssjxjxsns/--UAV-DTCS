package com.csu.cityuavdtcs.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 应用启动时初始化上传目录
 */
@Component
public class UploadDirectoryInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(UploadDirectoryInitializer.class);

    @Value("${upload.path:uploads}")
    private String uploadPath;

    @Override
    public void run(ApplicationArguments args) {
        try {
            Path path = Paths.get(uploadPath);
            if (!Files.exists(path)) {
                Files.createDirectories(path);
                log.info("创建上传目录: {}", path.toAbsolutePath());
            } else {
                log.info("上传目录已存在: {}", path.toAbsolutePath());
            }

            // 创建常用子目录
            String[] subDirs = {"aircraft", "avatar", "identity", "landing", "airspace"};
            for (String subDir : subDirs) {
                Path subPath = path.resolve(subDir);
                if (!Files.exists(subPath)) {
                    Files.createDirectories(subPath);
                    log.info("创建子目录: {}", subPath.toAbsolutePath());
                }
            }

            log.info("上传目录初始化完成");
        } catch (Exception e) {
            log.error("初始化上传目录失败", e);
        }
    }
}
