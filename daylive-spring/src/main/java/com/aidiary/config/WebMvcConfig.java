package com.aidiary.config;


import com.aidiary.framework.security.AuthInterceptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web Mvc配置:注册登录拦截器，配置登录/注册接口拦截
 * */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {
    @Autowired
    private AuthInterceptor authInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                //拦截所有 /api/* 的请求
                .addPathPatterns("/api/**")
                //排除登录和注册接口
                .excludePathPatterns(
                        "/api/auth/login-by-code", //登录
                        "/api/auth/refresh", //刷新token
                        "/api/auth/logout" //登出
                        // TODO: 后续微信回调 /api/wechat/callback 等免登录回调加到这里

                );
    }
}
