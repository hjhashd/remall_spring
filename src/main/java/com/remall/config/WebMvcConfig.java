package com.remall.config;

import com.remall.common.interceptor.AuthenticationInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

        private final AuthenticationInterceptor authenticationInterceptor;

        @org.springframework.beans.factory.annotation.Value("${file.upload.path}")
        private String fileUploadPath;

        @org.springframework.beans.factory.annotation.Value("${file.upload.mapping}")
        private String fileUploadMapping;

        @Override
        public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(authenticationInterceptor)
                                .addPathPatterns("/**")
                                .excludePathPatterns(
                                                "/user/login",
                                                "/user/register",
                                                "/ws/**",
                                                "/doc.html",
                                                "/webjars/**",
                                                "/swagger-resources/**",
                                                "/v3/api-docs/**",
                                                "/error",
                                                fileUploadMapping // 放行静态资源映射路径
                                );
        }

        @Override
        public void addResourceHandlers(
                        org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry registry) {
                // 配置静态资源映射
                registry.addResourceHandler(fileUploadMapping)
                                .addResourceLocations("file:" + fileUploadPath);
        }
}
