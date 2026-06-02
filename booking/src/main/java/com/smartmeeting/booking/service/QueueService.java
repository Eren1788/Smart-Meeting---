package com.smartmeeting.booking.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartmeeting.booking.entity.QueueEntity;
import com.smartmeeting.booking.mapper.*;
import com.smartmeeting.common.dto.MeetingCreateDTO;
import com.smartmeeting.common.dto.NoticeDTO;
import com.smartmeeting.common.entity.*;
import com.smartmeeting.common.feign.NoticeFeignClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static com.smartmeeting.common.constant.SystemConstants.*;

@Service
public class QueueService {

    @Autowired
    private QueueMapper queueMapper;

    @Autowired
    private BookingMapper bookingMapper;

    @Autowired
    private MeetingMapper meetingMapper;

    @Autowired
    private AttendeeMapper attendeeMapper;

    @Autowired
    private BookingUserMapper bookingUserMapper;

    @Autowired
    private BookingResourceMapper bookingResourceMapper;

    @Autowired
    private NoticeFeignClient noticeFeignClient;

    /**
     * 加入预约排队
     */
    @Transactional(rollbackFor = Exception.class)
    public Long joinQueue(MeetingCreateDTO dto, Long tenantId, Long userId) {
        // 检查是否已存在同一会议室+同一时段的排队
        Long existCount = queueMapper.selectCount(
                new LambdaQueryWrapper<QueueEntity>()
                        .eq(QueueEntity::getTenantId, tenantId)
                        .eq(QueueEntity::getRoomId, dto.getRoomId())
                        .eq(QueueEntity::getOrganizerId, userId)
                        .eq(QueueEntity::getStartTime, dto.getStartTime())
                        .eq(QueueEntity::getEndTime, dto.getEndTime())
                        .eq(QueueEntity::getStatus, 0)
        );
        if (existCount > 0) {
            throw new RuntimeException("您已排队该会议室该时段，请勿重复排队");
        }
        QueueEntity queue = new QueueEntity();
        queue.setTenantId(tenantId);
        queue.setRoomId(dto.getRoomId());
        queue.setTitle(dto.getTitle());
        queue.setContent(dto.getContent());
        queue.setOrganizerId(userId);
        queue.setStartTime(dto.getStartTime());
        queue.setEndTime(dto.getEndTime());
        queue.setAttendeeIds(dto.getAttendeeUserIds() != null
                ? dto.getAttendeeUserIds().stream().map(String::valueOf).collect(Collectors.joining(","))
                : "");
        queue.setStatus(0);
        queueMapper.insert(queue);
        return queue.getId();
    }

    /**
     * 每分钟检查一次排队队列
     */
    @Scheduled(fixedRate = 60000)
    public void processQueue() {
        List<QueueEntity> queues = queueMapper.selectWaitingQueues();
        for (QueueEntity q : queues) {
            try {
                tryBook(q);
            } catch (Exception ignored) {
            }
        }
    }

    /**
     * 查询用户的排队列表
     */
    public List<QueueEntity> getMyQueues(Long userId) {
        return queueMapper.selectList(
                new LambdaQueryWrapper<QueueEntity>()
                        .eq(QueueEntity::getOrganizerId, userId)
                        .eq(QueueEntity::getStatus, 0)
                        .orderByDesc(QueueEntity::getCreateTime)
        );
    }

    /**
     * 取消会议时主动触发排队检查
     */
    public void triggerAfterCancel(Long roomId, Long tenantId) {
        List<QueueEntity> queues = queueMapper.selectList(
                new LambdaQueryWrapper<QueueEntity>()
                        .eq(QueueEntity::getTenantId, tenantId)
                        .eq(QueueEntity::getRoomId, roomId)
                        .eq(QueueEntity::getStatus, 0)
                        .orderByAsc(QueueEntity::getCreateTime)
        );
        for (QueueEntity q : queues) {
            try {
                tryBook(q);
            } catch (Exception ignored) {}
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void tryBook(QueueEntity q) {
        // 如果开始时间已过，自动延后到当前时间（时长不变）
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime startTime = q.getStartTime();
        LocalDateTime endTime = q.getEndTime();
        if (startTime.isBefore(now)) {
            long duration = java.time.Duration.between(startTime, endTime).toMinutes();
            startTime = now;
            endTime = now.plusMinutes(duration > 0 ? duration : 60);
        }

        // 检查是否有冲突
        int conflictCount = bookingMapper.selectTimeConflictCount(
                q.getTenantId(), q.getRoomId(), startTime, endTime);
        if (conflictCount > 0) return; // 仍有冲突，等待下次检查

        // 创建会议（使用调整后的时间）
        MeetingEntity meeting = new MeetingEntity();
        meeting.setTenantId(q.getTenantId());
        meeting.setTitle(q.getTitle());
        meeting.setContent(q.getContent());
        meeting.setOrganizerId(q.getOrganizerId());
        meeting.setRoomId(q.getRoomId());
        meeting.setStartTime(startTime);
        meeting.setEndTime(endTime);
        meeting.setCheckInStatus(0);
        meeting.setStatus(0);
        meeting.setCreateTime(LocalDateTime.now());
        meetingMapper.insert(meeting);
        Long meetingId = meeting.getId();

        // 创建资源占用
        BookingEntity booking = new BookingEntity();
        booking.setTenantId(q.getTenantId());
        booking.setResourceId(q.getRoomId());
        booking.setStartTime(startTime);
        booking.setEndTime(endTime);
        booking.setBizType(BIZ_TYPE_MEETING);
        booking.setBizId(meetingId);
        booking.setStatus(0);
        bookingMapper.insert(booking);

        // 创建参会人（包含组织者自己 + 队列中的参会人）
        // 先把组织者加入
        AttendeeEntity orgAttendee = new AttendeeEntity();
        orgAttendee.setTenantId(q.getTenantId());
        orgAttendee.setMeetingId(meetingId);
        orgAttendee.setUserId(q.getOrganizerId());
        orgAttendee.setSignStatus(0);
        attendeeMapper.insert(orgAttendee);

        // 再把队列中的其他参会人加入
        if (q.getAttendeeIds() != null && !q.getAttendeeIds().isEmpty()) {
            for (String idStr : q.getAttendeeIds().split(",")) {
                idStr = idStr.trim();
                if (idStr.isEmpty()) continue;
                Long uid = Long.valueOf(idStr);
                AttendeeEntity attendee = new AttendeeEntity();
                attendee.setTenantId(q.getTenantId());
                attendee.setMeetingId(meetingId);
                attendee.setUserId(uid);
                attendee.setSignStatus(0);
                attendeeMapper.insert(attendee);

                // 发送通知
                NoticeDTO notice = new NoticeDTO();
                notice.setTenantId(q.getTenantId());
                notice.setNoticeType(NOTICE_TYPE_SYSTEM);
                notice.setTitle("排队预约成功：" + q.getTitle());
                notice.setContent("您排队的会议《" + q.getTitle() + "》已自动预约成功！");
                notice.setTargetUserId(uid);
                try { noticeFeignClient.sendNotice(notice); } catch (Exception ignored) {}
            }
        }

        // 给组织者发通知
        NoticeDTO orgNotice = new NoticeDTO();
        orgNotice.setTenantId(q.getTenantId());
        orgNotice.setNoticeType(NOTICE_TYPE_SYSTEM);
        orgNotice.setTitle("排队预约成功：" + q.getTitle());
        orgNotice.setContent("您排队的会议《" + q.getTitle() + "》会议室已空闲，已自动为您预约成功！");
        orgNotice.setTargetUserId(q.getOrganizerId());
        try { noticeFeignClient.sendNotice(orgNotice); } catch (Exception ignored) {}

        // 排队完成，删除排队记录
        queueMapper.deleteById(q.getId());
    }
}
