package com.smartmeeting.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

/**
 * 设备实体
 */
@Data
@TableName("res_device")
public class DeviceEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String name;
    private String code;
}
