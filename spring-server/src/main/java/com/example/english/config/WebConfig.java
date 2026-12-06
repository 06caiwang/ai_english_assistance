package com.example.english.config;

import com.example.english.security.AdminInterceptor;
import com.example.english.security.AuthInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebConfig implements WebMvcConfigurer {

    private final AuthInterceptor authInterceptor;
    private final AdminInterceptor adminInterceptor;

    /**
     * Spring Boot 只把 static/index.html 当根路径的欢迎页，
     * /admin/ 这种子目录不会自动找 index.html，会走到 404 再被全局异常兜成 5000。
     * 这里显式转发。
     */
    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/admin").setViewName("forward:/admin/index.html");
        registry.addViewController("/admin/").setViewName("forward:/admin/index.html");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 管理端：只认 role=admin 的 token
        registry.addInterceptor(adminInterceptor)
                .addPathPatterns("/api/admin/**")
                .excludePathPatterns("/api/admin/auth/**");
        // 用户端：/api/admin/** 必须排除，否则管理员的 token 会被当成无效用户 token
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/ping", "/api/auth/**", "/api/admin/**");
    }
}
