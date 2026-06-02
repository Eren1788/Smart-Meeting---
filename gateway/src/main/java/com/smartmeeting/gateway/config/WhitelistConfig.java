package com.smartmeeting.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 白名单配置
 */
@Data
@Component
@ConfigurationProperties(prefix = "gateway")
public class WhitelistConfig {
    private List<String> whitelist;
}
