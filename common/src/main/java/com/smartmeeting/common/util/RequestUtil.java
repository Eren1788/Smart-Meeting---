package com.smartmeeting.common.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * 请求工具类 - 获取当前请求中的用户信息
 */
public class RequestUtil {

    private static final String HEADER_USER_ID = "X-User-Id";
    private static final String HEADER_TENANT_ID = "X-Tenant-Id";
    private static final String HEADER_USER_ROLE = "X-User-Role";
    private static final String HEADER_AUTHORIZATION = "Authorization";

    /**
     * 从请求头获取用户ID
     */
    public static Long getUserId(HttpServletRequest request) {
        String userId = request.getHeader(HEADER_USER_ID);
        return userId != null ? Long.valueOf(userId) : null;
    }

    /**
     * 从请求头获取租户ID
     */
    public static Long getTenantId(HttpServletRequest request) {
        String tenantId = request.getHeader(HEADER_TENANT_ID);
        return tenantId != null ? Long.valueOf(tenantId) : null;
    }

    /**
     * 从请求头获取角色
     */
    public static String getRole(HttpServletRequest request) {
        return request.getHeader(HEADER_USER_ROLE);
    }

    /**
     * 从请求头获取Token
     */
    public static String getToken(HttpServletRequest request) {
        String auth = request.getHeader(HEADER_AUTHORIZATION);
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        return null;
    }
}
