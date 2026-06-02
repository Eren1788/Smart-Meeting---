package com.smartmeeting.booking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmeeting.common.entity.AttendeeEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AttendeeMapper extends BaseMapper<AttendeeEntity> {

    /**
     * 查询会议的所有参会人
     */
    @Select("SELECT * FROM biz_meeting_attendee WHERE meeting_id = #{meetingId}")
    List<AttendeeEntity> selectByMeetingId(@Param("meetingId") Long meetingId);

    /**
     * 查询用户是否是指定会议的参会人
     */
    @Select("SELECT COUNT(1) FROM biz_meeting_attendee WHERE meeting_id = #{meetingId} AND user_id = #{userId}")
    int countAttendee(@Param("meetingId") Long meetingId, @Param("userId") Long userId);
}
