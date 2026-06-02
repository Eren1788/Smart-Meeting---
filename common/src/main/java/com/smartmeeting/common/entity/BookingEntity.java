package com.smartmeeting.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 资源占用流水实体
 */
@Data
@TableName("res_booking")
public class BookingEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long resourceId;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private String bizType;
    private Long bizId;
    private Integer status;
}
