package com.nuist.exc.interceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class LoginInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        //拦截器判断用户对应的session中是否有userId属性
        //如果有就放行，没有就拦截
//        return request.getSession().getAttribute("userId") != null;
        if(request.getSession().getAttribute("userId") == null){
            //没登陆就回到登陆页面（这里得写一个专门的登陆界面
            //
            response.sendRedirect("/login.html");
            return false;
        }else {
            return true;
        }
    }
}
