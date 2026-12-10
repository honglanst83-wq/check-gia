package com.checkgia.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Phuc vu anh upload tu thu muc data/photos qua /photos/** (chi sau khi dang nhap). */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload-dir:./data/photos}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        registry.addResourceHandler("/photos/**")
                .addResourceLocations("file:" + dir + "/");
    }
}
