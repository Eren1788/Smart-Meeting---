package com.smartmeeting.auth.controller;

import com.smartmeeting.common.dto.LoginDTO;
import com.smartmeeting.common.dto.RegisterDTO;
import com.smartmeeting.common.dto.Result;
import com.smartmeeting.common.entity.UserEntity;
import com.smartmeeting.auth.service.AuthService;
import com.smartmeeting.common.util.RequestUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    /**
     * 用户登录
     */
    @PostMapping("/login")
    public Result<?> login(@RequestBody LoginDTO dto) {
        try {
            return Result.success(authService.login(dto));
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    public Result<?> register(@RequestBody RegisterDTO dto) {
        try {
            return Result.success(authService.register(dto));
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取当前登录用户信息（刷新页面时恢复状态）
     */
    @GetMapping("/current-user")
    public Result<?> getCurrentUser(HttpServletRequest request) {
        Long userId = RequestUtil.getUserId(request);
        if (userId == null) {
            return Result.unauthorized();
        }
        UserEntity user = authService.getCurrentUser(userId);
        if (user == null) {
            return Result.unauthorized();
        }
        return Result.success(user);
    }

    /**
     * 获取当前租户的用户列表（查询参会人用）
     */
    @GetMapping("/users")
    public Result<?> getUserList(HttpServletRequest request) {
        Long tenantId = RequestUtil.getTenantId(request);
        if (tenantId == null) return Result.error("缺少租户信息");
        return Result.success(authService.getUserListByTenantId(tenantId));
    }

    /**
     * 修改企业名称
     */
    @PutMapping("/tenant-name")
    public Result<?> updateTenantName(HttpServletRequest request, @RequestBody java.util.Map<String, String> body) {
        Long tenantId = RequestUtil.getTenantId(request);
        String name = body.get("name");
        if (name == null || name.trim().isEmpty()) {
            return Result.error("企业名称不能为空");
        }
        authService.updateTenantName(tenantId, name);
        return Result.success();
    }

    /**
     * 内部调用 - 根据ID查询用户
     */
    @GetMapping("/inner/user/{userId}")
    public Result<UserEntity> getUserById(@PathVariable Long userId) {
        return Result.success(authService.getUserById(userId));
    }
}
