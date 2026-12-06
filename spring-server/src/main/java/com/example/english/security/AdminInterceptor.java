package com.example.english.security;

import com.example.english.common.BizException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** 管理端拦截器：只认 role=admin 的 token，用户 token 进不来。 */
@Component
@RequiredArgsConstructor
public class AdminInterceptor implements HandlerInterceptor {

    private final JwtUtil jwtUtil;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new BizException(401, "请先登录管理端");
        }
        Long adminId = jwtUtil.parseAdmin(header.substring(7).trim());
        if (adminId == null) {
            throw new BizException(401, "管理员登录已过期，请重新登录");
        }
        request.setAttribute("adminId", adminId);
        return true;
    }
}
