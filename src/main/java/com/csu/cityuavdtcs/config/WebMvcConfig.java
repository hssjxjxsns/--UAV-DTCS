package com.csu.cityuavdtcs.config;

import com.csu.cityuavdtcs.interceptor.AuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.beans.factory.annotation.Value;

import java.nio.file.Paths;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
    private final AuthInterceptor authInterceptor;

    @Value("${upload.path:uploads}")
    private String uploadPath;

    public WebMvcConfig(AuthInterceptor authInterceptor) {
        this.authInterceptor = authInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/auth/**",
                                     "/api/public/**",
                                     "/api/location/**",
                                     "/api/buildings",
                                     "/api/buildings/**",
                                     "/api/roads/**",
                                     "/api/statistics/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 保留本地开发时对 /uploads/** 的静态映射，回退到本地存储时可以访问文件
        String absolutePath = Paths.get(uploadPath).toAbsolutePath().toString();
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + absolutePath + "/");
    }
}
