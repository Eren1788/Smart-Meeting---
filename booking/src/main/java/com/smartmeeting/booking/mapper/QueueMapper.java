package com.smartmeeting.booking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmeeting.booking.entity.QueueEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface QueueMapper extends BaseMapper<QueueEntity> {

    @Select("SELECT * FROM biz_booking_queue WHERE status = 0 ORDER BY create_time ASC")
    List<QueueEntity> selectWaitingQueues();
}
