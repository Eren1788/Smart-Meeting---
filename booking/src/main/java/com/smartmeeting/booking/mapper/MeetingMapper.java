package com.smartmeeting.booking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmeeting.common.entity.MeetingEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface MeetingMapper extends BaseMapper<MeetingEntity> {

    /**
     * 查询用户的会议列表
     */
    @Select("SELECT DISTINCT m.* FROM biz_meeting m " +
            "LEFT JOIN biz_meeting_attendee a ON m.id = a.meeting_id " +
            "WHERE (m.organizer_id = #{userId} OR a.user_id = #{userId}) " +
            "ORDER BY m.start_time DESC")
    List<MeetingEntity> selectMyMeetings(
            @Param("tenantId") Long tenantId,
            @Param("userId") Long userId);

    /**
     * 超时未签到会议（用于MQ消费）
     */
    @Select("SELECT * FROM biz_meeting " +
            "WHERE id = #{meetingId} AND check_in_status = 0 AND status = 0")
    MeetingEntity selectPendingCheckIn(@Param("meetingId") Long meetingId);
}
