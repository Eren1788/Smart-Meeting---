package com.smartmeeting.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

/**
 * 会议室设备关联实体
 */
@Data
@TableName("rel_room_device")
public class RoomDeviceEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long roomId;
    private Long deviceId;
}
