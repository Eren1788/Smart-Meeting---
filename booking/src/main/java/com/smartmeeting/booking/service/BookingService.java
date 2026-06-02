package com.smartmeeting.booking.service;

import com.smartmeeting.common.dto.MeetingCreateDTO;
import com.smartmeeting.common.dto.MeetingDetailDTO;
import com.smartmeeting.common.entity.MeetingEntity;
import com.smartmeeting.common.entity.AttendeeEntity;

import java.util.List;

public interface BookingService {

    /**
     * 预约并创建会议（核心方法）
     */
    Long bookAndCreateMeeting(MeetingCreateDTO dto, Long tenantId, Long userId);

    /**
     * 取消会议
     */
    void cancelMeeting(Long meetingId, Long tenantId, Long userId);

    /**
     * 获取我的会议列表
     */
    List<MeetingEntity> getMyMeetings(Long tenantId, Long userId);

    /**
     * 获取会议详情
     */
    MeetingDetailDTO getMeetingDetail(Long meetingId, Long tenantId);

    /**
     * 组织者签到
     */
    void checkIn(Long meetingId, Long userId, Long tenantId, String clientIp);

    /**
     * 参会人签到
     */
    void attendeeSign(Long meetingId, Long userId, Long tenantId, String clientIp);

    /**
     * 获取签到状态
     */
    MeetingDetailDTO getSignStatus(Long meetingId);

    /**
     * 物理删除会议
     */
    void deleteMeeting(Long meetingId);

    /**
     * 结束会议
     */
    void endMeeting(Long meetingId, Long userId, Long tenantId);

    /**
     * 更新会议时间
     */
    void updateMeetingTime(Long meetingId, Long userId, java.time.LocalDateTime startTime, java.time.LocalDateTime endTime);

    /**
     * 超时释放会议（MQ消费者调用）
     */
    void releaseMeeting(Long meetingId);
}
