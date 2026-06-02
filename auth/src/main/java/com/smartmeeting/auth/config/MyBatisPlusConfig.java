package com.smartmeeting.auth.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.TenantLineInnerInterceptor;
import com.smartmeeting.auth.service.TenantContext;
import com.baomidou.mybatisplus.extension.plugins.handler.TenantLineHandler;
import net.sf.jsqlparser.expression.Expression;
import net.sf.jsqlparser.expression.LongValue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis Plus 多租户配置
 */
@Configuration
public class MyBatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new TenantLineInnerInterceptor(new TenantLineHandler() {
            @Override
            public Expression getTenantId() {
                Long tenantId = TenantContext.getCurrentTenantId();
                return tenantId != null ? new LongValue(tenantId) : new LongValue(0);
            }

            @Override
            public boolean ignoreTable(String tableName) {
                // sys_tenant、sys_user 表不自动拼接 tenant_id
                return "sys_tenant".equals(tableName) || "sys_user".equals(tableName);
            }
        }));
        return interceptor;
    }
}
