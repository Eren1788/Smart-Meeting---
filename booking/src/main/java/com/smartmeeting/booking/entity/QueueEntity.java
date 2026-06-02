package com.smartmeeting.booking.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 预约排队实体
 */
@Data
@TableName("biz_booking_queue")
public class QueueEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long roomId;
    private String title;
    private String content;
    private Long organizerId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String attendeeIds; // 逗号分隔
    private Integer status; // 0:排队中 1:已预约 2:已取消
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
