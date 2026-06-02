package com.smartmeeting.auth.service;

/**
 * 租户上下文 - 存储当前请求的租户ID
 */
public class TenantContext {
    private static final ThreadLocal<Long> TENANT_HOLDER = new ThreadLocal<>();

    public static void setCurrentTenantId(Long tenantId) {
        TENANT_HOLDER.set(tenantId);
    }

    public static Long getCurrentTenantId() {
        return TENANT_HOLDER.get();
    }

    public static void clear() {
        TENANT_HOLDER.remove();
    }
}
