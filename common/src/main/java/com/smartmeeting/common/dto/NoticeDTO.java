package com.smartmeeting.common.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 通知服务传输DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NoticeDTO {
    private Long tenantId;
    private String noticeType;
    private String title;
    private String content;
    private Long targetUserId;
}
