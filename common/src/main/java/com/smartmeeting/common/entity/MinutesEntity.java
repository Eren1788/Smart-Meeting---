package com.smartmeeting.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 会议纪要实体
 */
@Data
@TableName("biz_meeting_minutes")
public class MinutesEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long meetingId;
    private String content;
    private String aiSummary;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
