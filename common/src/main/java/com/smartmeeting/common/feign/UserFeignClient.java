package com.smartmeeting.common.feign;

import com.smartmeeting.common.dto.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 用户服务 Feign 客户端（Auth服务内部调用）
 */
@FeignClient(name = "smart-meeting-auth", contextId = "userClient")
public interface UserFeignClient {

    @GetMapping("/api/auth/inner/user/{userId}")
    Result<com.smartmeeting.common.entity.UserEntity> getUserById(@PathVariable("userId") Long userId);
}
