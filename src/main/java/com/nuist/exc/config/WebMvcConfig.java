package com.nuist.exc.config;

import com.nuist.exc.interceptor.LoginInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {
    private final LoginInterceptor loginInterceptor;

    //注册登陆的拦截方法
    //作业 4.6.3：仅 POST/PUT/DELETE 需要登录，GET 查询类接口不做强制校验
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(loginInterceptor)
                .addPathPatterns("/api/users/**")
                .excludePathPatterns(
                        "/api/users",          // GET 分页列表
                        "/api/users/*",         // GET 单用户 + 注解练习端点
                        "/api/users/*/*"        // GET profile / orders
                );
    }
}
