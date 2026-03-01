package com.remall.common.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.remall.common.context.UserContext;
import com.remall.common.result.Result;
import com.remall.common.util.JwtUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import com.remall.service.UserService;
import com.remall.entity.User;

@Component
@RequiredArgsConstructor
public class AuthenticationInterceptor implements HandlerInterceptor {

    private final JwtUtils jwtUtils;
    private final UserService userService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }

        HandlerMethod handlerMethod = (HandlerMethod) handler;

        boolean isAuthenticated = false;

        // 1. Try to parse token if present
        String authHeader = request.getHeader("Authorization");
        if (StringUtils.hasText(authHeader) && authHeader.startsWith("Bearer ")) {
            String authToken = authHeader.substring(7);
            if (jwtUtils.validateToken(authToken)) {
                Long userId = jwtUtils.extractUserId(authToken);
                UserContext.setUserId(userId);
                isAuthenticated = true;
            }
        }

        // 2. Check AdminOnly
        boolean isAdminOnly = handlerMethod.getMethodAnnotation(com.remall.common.annotation.AdminOnly.class) != null ||
                handlerMethod.getBeanType().getAnnotation(com.remall.common.annotation.AdminOnly.class) != null;

        if (isAdminOnly) {
            if (!isAuthenticated) {
                return reject(response, "Need to login");
            }
            User user = userService.getById(UserContext.getUserId());
            if (user == null || !"ADMIN".equals(user.getRole())) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN); // 403
                response.setContentType("application/json;charset=UTF-8");
                Result<Object> result = Result.failed("Access Denied: Admins Only");
                response.getWriter().write(objectMapper.writeValueAsString(result));
                return false;
            }
        }

        // 3. Check SellerOnly
        boolean isSellerOnly = handlerMethod.getMethodAnnotation(com.remall.common.annotation.SellerOnly.class) != null
                ||
                handlerMethod.getBeanType().getAnnotation(com.remall.common.annotation.SellerOnly.class) != null;

        if (isSellerOnly) {
            if (!isAuthenticated) {
                return reject(response, "Need to login");
            }
            User user = userService.getById(UserContext.getUserId());
            if (user == null || !"SELLER".equals(user.getRole())) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN); // 403
                response.setContentType("application/json;charset=UTF-8");
                Result<Object> result = Result.failed("Access Denied: Sellers Only");
                response.getWriter().write(objectMapper.writeValueAsString(result));
                return false;
            }
        }

        if (isAuthenticated) {
            return true;
        }

        // 4. If token invalid or missing, check if AnonymousAccess is allowed
        if (handlerMethod.getMethodAnnotation(com.remall.common.annotation.AnonymousAccess.class) != null ||
                handlerMethod.getBeanType().getAnnotation(com.remall.common.annotation.AnonymousAccess.class) != null) {
            return true;
        }

        // 5. Otherwise, return 401
        return reject(response, "Unauthorized");
    }

    private boolean reject(HttpServletResponse response, String msg) throws Exception {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        Result<Object> result = Result.unauthorized(null);
        response.getWriter().write(objectMapper.writeValueAsString(result));
        return false;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex)
            throws Exception {
        UserContext.clear();
    }
}
