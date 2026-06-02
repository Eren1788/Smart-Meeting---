package com.smartmeeting.auth.service;

import com.smartmeeting.common.dto.LoginDTO;
import com.smartmeeting.common.dto.LoginResultDTO;
import com.smartmeeting.common.dto.RegisterDTO;
import com.smartmeeting.common.entity.UserEntity;

public interface AuthService {

    /**
     * 用户登录
     */
    LoginResultDTO login(LoginDTO dto);

    /**
     * 用户注册
     */
    LoginResultDTO register(RegisterDTO dto);

    /**
     * 根据ID查询用户
     */
    UserEntity getUserById(Long userId);

    /**
     * 获取当前登录用户
     */
    UserEntity getCurrentUser(Long userId);

    /**
     * 根据租户ID获取用户列表
     */
    java.util.List<UserEntity> getUserListByTenantId(Long tenantId);

    /**
     * 修改租户名称
     */
    void updateTenantName(Long tenantId, String name);
}
