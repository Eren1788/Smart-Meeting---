package com.smartmeeting.auth.service;

import cn.hutool.crypto.digest.DigestUtil;
import com.smartmeeting.common.dto.LoginDTO;
import com.smartmeeting.common.dto.LoginResultDTO;
import com.smartmeeting.common.dto.RegisterDTO;
import com.smartmeeting.common.entity.TenantEntity;
import com.smartmeeting.common.entity.UserEntity;
import com.smartmeeting.common.util.JwtUtil;
import com.smartmeeting.auth.mapper.TenantMapper;
import com.smartmeeting.auth.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AuthServiceImpl implements AuthService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private TenantMapper tenantMapper;

    @Override
    public LoginResultDTO login(LoginDTO dto) {
        // 校验用户
        UserEntity user = userMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserEntity>()
                        .eq(UserEntity::getUsername, dto.getUsername())
        );
        if (user == null) {
            throw new RuntimeException("用户名或密码错误");
        }

        // 校验密码（MD5加密对比）
        String encryptedPwd = DigestUtil.md5Hex(dto.getPassword());
        if (!user.getPassword().equals(encryptedPwd)) {
            throw new RuntimeException("用户名或密码错误");
        }

        // 查询租户信息
        TenantEntity tenant = tenantMapper.selectById(user.getTenantId());
        if (tenant == null || tenant.getStatus() == 0) {
            throw new RuntimeException("租户已冻结或不存在");
        }

        // 生成Token
        String token = JwtUtil.generateToken(user.getId(), user.getTenantId(), user.getRole());

        LoginResultDTO result = new LoginResultDTO();
        result.setToken(token);
        result.setUserId(user.getId());
        result.setTenantId(user.getTenantId());
        result.setRole(user.getRole());
        result.setNickname(user.getNickname());
        result.setTenantName(tenant.getName());
        return result;
    }

    @Override
    public LoginResultDTO register(RegisterDTO dto) {
        // 校验用户名唯一性
        Long count = userMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<UserEntity>()
                        .eq(UserEntity::getUsername, dto.getUsername())
        );
        if (count > 0) {
            throw new RuntimeException("用户名已存在");
        }

        // 默认加入租户1（共享同一数据源）
        Long tenantId = dto.getTenantId() != null ? dto.getTenantId() : 1L;

        // 创建用户
        UserEntity user = new UserEntity();
        user.setTenantId(tenantId);
        user.setUsername(dto.getUsername());
        user.setPassword(DigestUtil.md5Hex(dto.getPassword()));
        user.setNickname(dto.getNickname() != null ? dto.getNickname() : dto.getUsername());
        user.setEmail(dto.getEmail());
        user.setDepartment(dto.getDepartment());
        user.setRole("USER");
        userMapper.insert(user);

        // 生成Token
        String token = JwtUtil.generateToken(user.getId(), user.getTenantId(), user.getRole());

        LoginResultDTO result = new LoginResultDTO();
        result.setToken(token);
        result.setUserId(user.getId());
        result.setTenantId(user.getTenantId());
        result.setRole(user.getRole());
        result.setNickname(user.getNickname());
        return result;
    }

    @Override
    public UserEntity getUserById(Long userId) {
        return userMapper.selectById(userId);
    }

    @Override
    public UserEntity getCurrentUser(Long userId) {
        return userMapper.selectById(userId);
    }

    @Override
    public java.util.List<UserEntity> getUserListByTenantId(Long tenantId) {
        // 返回所有用户（单租户模式，不限制租户）
        return userMapper.selectList(null);
    }

    @Override
    public void updateTenantName(Long tenantId, String name) {
        TenantEntity tenant = tenantMapper.selectById(tenantId);
        if (tenant != null) {
            tenant.setName(name);
            tenantMapper.updateById(tenant);
        }
    }
}
