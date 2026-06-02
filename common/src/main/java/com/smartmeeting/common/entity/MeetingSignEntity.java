package com.smartmeeting.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 签到流水实体
 */
@Data
@TableName("biz_meeting_sign")
public class MeetingSignEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long meetingId;
    private Long userId;
    private String clientIp;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
