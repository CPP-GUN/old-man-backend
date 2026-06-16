package com.wolf.ai_talk_with_children.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Value("${file.upload.path}")
    private String uploadRootPath;

    @Value("${file.upload.access-path}")
    private String accessPath;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 关键：映射URL前缀到服务器绝对目录（必须加file:前缀）
        registry.addResourceHandler(accessPath + "**")
                .addResourceLocations("file:" + uploadRootPath + accessPath);
    }
}