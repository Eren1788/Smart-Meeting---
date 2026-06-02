package com.smartmeeting.resource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmeeting.common.entity.RoomDeviceEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface RoomDeviceMapper extends BaseMapper<RoomDeviceEntity> {

    /**
     * 查询会议室关联的设备ID列表
     */
    @Select("SELECT device_id FROM rel_room_device WHERE room_id = #{roomId}")
    List<Long> selectDeviceIdsByRoomId(@Param("roomId") Long roomId);
}
