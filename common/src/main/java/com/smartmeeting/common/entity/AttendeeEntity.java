package com.smartmeeting.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 参会人实体
 */
@Data
@TableName("biz_meeting_attendee")
public class AttendeeEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long meetingId;
    private Long userId;
    private Integer signStatus;
    private LocalDateTime signTime;
}
