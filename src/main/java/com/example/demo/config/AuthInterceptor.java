package com.example.demo.config;

import com.example.demo.common.BusinessException;
import com.example.demo.user.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final AuthService authService;
    public AuthInterceptor(AuthService authService){
        this.authService=authService;
    }
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler){
        String method=request.getMethod();
        String path=request.getRequestURI();
        if("GET".equalsIgnoreCase(method) && (path.startsWith("/api/items") || "/api/claims".equals(path))){
            return true;
        }
        String token=request.getHeader("X-Token");
        if(token==null || token.isEmpty()){
            throw new BusinessException("请先登录");
        }
        Long userId=authService.requireUserId(token);
        request.setAttribute("userId", userId);
        return true;
    }
}
