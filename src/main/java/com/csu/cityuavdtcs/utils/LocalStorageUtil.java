package com.csu.cityuavdtcs.utils;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Component
public class LocalStorageUtil {

    @Value("${upload.path:uploads}")
    private String uploadRootPath;

    @Value("${server.port:8080}")
    private String serverPort;

    public String upload(InputStream inputStream, long size, String originalFilename, String folder) {
        try {
            // 构建存储路径
            String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
            String ext = "";
            int idx = originalFilename.lastIndexOf('.');
            if (idx >= 0) ext = originalFilename.substring(idx);
            String uuid = UUID.randomUUID().toString().replaceAll("-", "");
            
            String prefix = folder != null && !folder.isEmpty() ? folder : "others";
            String relativePath = prefix + "/" + date + "/" + uuid + ext;
            
            // 创建目录
            Path uploadPath = Paths.get(uploadRootPath, prefix, date);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }
            
            // 保存文件
            Path filePath = uploadPath.resolve(uuid + ext);
            Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
            
            // 返回相对URL路径（前端通过 /uploads/ 访问）
            return "/uploads/" + relativePath;
        } catch (IOException e) {
            throw new RuntimeException("文件保存失败: " + e.getMessage(), e);
        }
    }
}
