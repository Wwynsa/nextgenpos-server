package cn.edu.scau.mis.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 全局跨域配置（课程实验用）。
 *
 * 背景：前端默认走 Vite dev-server 的 proxy（见 mis-vue/vite.config.ts），浏览器只请求
 * http://localhost:5173/api/**，由 dev-server 转发到 8080，属于同源请求，不触发同源策略。
 * 如果把 proxy 注释掉、让 Axios 直接请求 http://localhost:8080/api/**，
 * Origin 为 http://localhost:5173，与 8080 端口不同即跨域：
 * 未配置 CORS 时 Spring MVC 会把浏览器的 OPTIONS 预检请求直接拒绝为 403（已实测），
 * 页面上就会出现 "blocked by CORS policy" 报错。
 *
 * 本类是一个独立新增文件，重启后端后生效；
 * 如果作业只要求前端 proxy 方案，直接删除本文件即可，不影响任何既有代码。
 */
 @Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns(
                        "http://localhost:[*]",
                        "http://127.0.0.1:[*]",
                        "http://43.139.194.13:[*]"
                )
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .maxAge(3600);
    }
}
