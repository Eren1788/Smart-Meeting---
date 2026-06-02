package com.smartmeeting.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 登录响应DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginResultDTO {
    private String token;
    private Long userId;
    private Long tenantId;
    private String role;
    private String nickname;
    private String tenantName;
}
