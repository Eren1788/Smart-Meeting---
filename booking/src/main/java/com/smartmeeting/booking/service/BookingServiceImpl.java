package com.smartmeeting.booking.service;

import cn.hutool.core.date.DateUtil;
import com.smartmeeting.common.dto.MeetingCreateDTO;
import com.smartmeeting.common.dto.MeetingDetailDTO;
import com.smartmeeting.common.dto.NoticeDTO;
import com.smartmeeting.common.entity.*;
import com.smartmeeting.common.feign.NoticeFeignClient;
import com.smartmeeting.booking.mapper.*;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static com.smartmeeting.common.constant.SystemConstants.*;

@Service
public class BookingServiceImpl implements BookingService {

    @Autowired
    private MeetingMapper meetingMapper;

    @Autowired
    private BookingMapper bookingMapper;

    @Autowired
    private AttendeeMapper attendeeMapper;

    @Autowired
    private MeetingSignMapper meetingSignMapper;

    @Autowired
    private RedissonClient redissonClient;

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private NoticeFeignClient noticeFeignClient;

    @Autowired
    private BookingResourceMapper bookingResourceMapper;

    @Autowired
    private BookingUserMapper bookingUserMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long bookAndCreateMeeting(MeetingCreateDTO dto, Long tenantId, Long userId) {
        // 1. 构建分布式锁Key
        String dateStr = dto.getStartTime().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String lockKey = REDIS_LOCK_ROOM_PREFIX + dto.getRoomId() + ":date:" + dateStr;
        RLock lock = redissonClient.getLock(lockKey);

        try {
            // 2. 获取分布式锁（等待3秒，锁30秒自动释放）
            boolean isLocked = lock.tryLock(3, 30, TimeUnit.SECONDS);
            if (!isLocked) {
                throw new RuntimeException("系统繁忙，请稍后重试");
            }

            // 3. 校验时间冲突
            int conflictCount = bookingMapper.selectTimeConflictCount(
                    tenantId, dto.getRoomId(), dto.getStartTime(), dto.getEndTime());
            if (conflictCount > 0) {
                throw new RuntimeException("该时段会议室已被占用");
            }

            // 4. 创建会议
            MeetingEntity meeting = new MeetingEntity();
            meeting.setTenantId(tenantId);
            meeting.setTitle(dto.getTitle());
            meeting.setContent(dto.getContent());
            meeting.setOrganizerId(userId);
            meeting.setRoomId(dto.getRoomId());
            meeting.setStartTime(dto.getStartTime());
            meeting.setEndTime(dto.getEndTime());
            meeting.setCheckInStatus(SIGN_STATUS_UNSIGNED);
            meeting.setStatus(MEETING_STATUS_PENDING);
            meeting.setCreateTime(LocalDateTime.now());
            meetingMapper.insert(meeting);
            Long meetingId = meeting.getId();

            // 5. 创建资源占用记录
            BookingEntity booking = new BookingEntity();
            booking.setTenantId(tenantId);
            booking.setResourceId(dto.getRoomId());
            booking.setStartTime(dto.getStartTime());
            booking.setEndTime(dto.getEndTime());
            booking.setBizType(BIZ_TYPE_MEETING);
            booking.setBizId(meetingId);
            booking.setStatus(BOOKING_STATUS_OCCUPIED);
            bookingMapper.insert(booking);

            // 6. 创建参会人员
            if (dto.getAttendeeUserIds() != null) {
                for (Long attendeeId : dto.getAttendeeUserIds()) {
                    AttendeeEntity attendee = new AttendeeEntity();
                    attendee.setTenantId(tenantId);
                    attendee.setMeetingId(meetingId);
                    attendee.setUserId(attendeeId);
                    attendee.setSignStatus(SIGN_STATUS_UNSIGNED);
                    attendeeMapper.insert(attendee);
                }
            }

            // 7. 投递MQ延迟消息（15分钟后检查签到）
            rabbitTemplate.convertAndSend(DELAY_EXCHANGE, DELAY_ROUTING_KEY, meetingId, message -> {
                message.getMessageProperties().setDelay((int) (DELAY_RELEASE_MINUTES * 60 * 1000));
                return message;
            });

            // 8. 发送通知（异步）
            if (dto.getAttendeeUserIds() != null) {
                for (Long attendeeId : dto.getAttendeeUserIds()) {
                    NoticeDTO notice = new NoticeDTO();
                    notice.setTenantId(tenantId);
                    notice.setNoticeType(NOTICE_TYPE_MEETING_INVITE);
                    notice.setTitle("会议邀请：" + dto.getTitle());
                    notice.setContent("您被邀请参加《" + dto.getTitle() + "》，时间："
                            + DateUtil.formatLocalDateTime(dto.getStartTime()));
                    notice.setTargetUserId(attendeeId);
                    try {
                        noticeFeignClient.sendNotice(notice);
                    } catch (Exception ignored) {
                        // 通知失败不影响主流程
                    }
                }
            }

            return meetingId;

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("系统繁忙，请稍后重试");
        } finally {
            if (lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cancelMeeting(Long meetingId, Long tenantId, Long userId) {
        MeetingEntity meeting = meetingMapper.selectById(meetingId);
        if (meeting == null) {
            throw new RuntimeException("会议不存在");
        }
        if (!meeting.getOrganizerId().equals(userId)) {
            throw new RuntimeException("只有组织者可以取消会议");
        }
        if (meeting.getStatus() != MEETING_STATUS_PENDING && meeting.getStatus() != MEETING_STATUS_IN_PROGRESS) {
            throw new RuntimeException("当前状态不允许取消");
        }

        // 更新会议状态
        meeting.setStatus(MEETING_STATUS_ENDED);
        meetingMapper.updateById(meeting);

        // 释放资源占用
        BookingEntity booking = bookingMapper.selectByBizId(BIZ_TYPE_MEETING, meetingId);
        if (booking != null) {
            booking.setStatus(BOOKING_STATUS_RELEASED);
            bookingMapper.updateById(booking);
        }

        // 发送取消通知
        List<AttendeeEntity> attendees = attendeeMapper.selectByMeetingId(meetingId);
        for (AttendeeEntity attendee : attendees) {
            NoticeDTO notice = new NoticeDTO();
            notice.setTenantId(tenantId);
            notice.setNoticeType(NOTICE_TYPE_MEETING_CANCEL);
            notice.setTitle("会议取消：" + meeting.getTitle());
            notice.setContent("会议《" + meeting.getTitle() + "》已被组织者取消");
            notice.setTargetUserId(attendee.getUserId());
            try {
                noticeFeignClient.sendNotice(notice);
            } catch (Exception ignored) {
            }
        }

    }

    @Override
    public List<MeetingEntity> getMyMeetings(Long tenantId, Long userId) {
        return meetingMapper.selectMyMeetings(tenantId, userId);
    }

    @Override
    public MeetingDetailDTO getMeetingDetail(Long meetingId, Long tenantId) {
        MeetingEntity meeting = meetingMapper.selectById(meetingId);
        if (meeting == null) {
            throw new RuntimeException("会议不存在");
        }

        MeetingDetailDTO dto = new MeetingDetailDTO();
        // 自动结束：会议进行中但已超过结束时间 → 改为已结束
        if (meeting.getStatus() == MEETING_STATUS_IN_PROGRESS && meeting.getEndTime().isBefore(LocalDateTime.now())) {
            meeting.setStatus(MEETING_STATUS_ENDED);
            meetingMapper.updateById(meeting);
        }

        dto.setId(meeting.getId());
        dto.setTitle(meeting.getTitle());
        dto.setContent(meeting.getContent());
        dto.setOrganizerId(meeting.getOrganizerId());
        dto.setRoomId(meeting.getRoomId());
        dto.setStartTime(meeting.getStartTime());
        dto.setEndTime(meeting.getEndTime());
        dto.setCheckInStatus(meeting.getCheckInStatus());
        dto.setStatus(meeting.getStatus());
        dto.setCreateTime(meeting.getCreateTime());

        // 查询会议室信息
        ResourceEntity room = bookingResourceMapper.selectById(meeting.getRoomId());
        if (room != null) {
            dto.setRoomName(room.getName());
            dto.setRoomLocation(room.getLocation());
            dto.setRoomCapacity(room.getCapacity());
        }

        // 查询组织者信息
        UserEntity organizer = bookingUserMapper.selectById(meeting.getOrganizerId());
        if (organizer != null) {
            dto.setOrganizerName(organizer.getNickname());
            dto.setOrganizerDepartment(organizer.getDepartment());
        }

        // 查询参会人列表
        List<AttendeeEntity> attendeeRecords = attendeeMapper.selectByMeetingId(meetingId);
        List<MeetingDetailDTO.AttendeeInfo> attendeeInfos = attendeeRecords.stream().map(a -> {
            MeetingDetailDTO.AttendeeInfo info = new MeetingDetailDTO.AttendeeInfo();
            info.setId(a.getId());
            info.setUserId(a.getUserId());
            info.setSignStatus(a.getSignStatus());
            UserEntity u = bookingUserMapper.selectById(a.getUserId());
            if (u != null) {
                info.setNickname(u.getNickname());
                info.setDepartment(u.getDepartment());
            }
            return info;
        }).collect(Collectors.toList());
        dto.setAttendees(attendeeInfos);

        return dto;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void checkIn(Long meetingId, Long userId, Long tenantId, String clientIp) {
        MeetingEntity meeting = meetingMapper.selectById(meetingId);
        if (meeting == null) {
            throw new RuntimeException("会议不存在");
        }
        if (!meeting.getOrganizerId().equals(userId)) {
            throw new RuntimeException("只有组织者可以执行签到");
        }
        if (meeting.getCheckInStatus() == SIGN_STATUS_SIGNED) {
            throw new RuntimeException("已经签到过了");
        }
        if (meeting.getStatus() != MEETING_STATUS_PENDING) {
            throw new RuntimeException("会议已结束或已释放");
        }

        // 更新签到状态
        meeting.setCheckInStatus(SIGN_STATUS_SIGNED);
        meeting.setStatus(MEETING_STATUS_IN_PROGRESS);
        meetingMapper.updateById(meeting);

        // 写入签到流水
        MeetingSignEntity sign = new MeetingSignEntity();
        sign.setTenantId(tenantId);
        sign.setMeetingId(meetingId);
        sign.setUserId(userId);
        sign.setClientIp(clientIp);
        meetingSignMapper.insert(sign);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void attendeeSign(Long meetingId, Long userId, Long tenantId, String clientIp) {
        // 校验会议状态（必须组织者已签到，会议处于进行中）
        MeetingEntity meeting = meetingMapper.selectById(meetingId);
        if (meeting == null) {
            throw new RuntimeException("会议不存在");
        }
        if (meeting.getStatus() != MEETING_STATUS_IN_PROGRESS) {
            throw new RuntimeException("会议尚未开始签到，请等待组织者开启");
        }

        // 校验参会人
        int count = attendeeMapper.countAttendee(meetingId, userId);
        if (count == 0) {
            throw new RuntimeException("您不是该会议的参会人");
        }

        // 更新参会人签到状态
        List<AttendeeEntity> attendees = attendeeMapper.selectByMeetingId(meetingId);
        for (AttendeeEntity attendee : attendees) {
            if (attendee.getUserId().equals(userId)) {
                attendee.setSignStatus(SIGN_STATUS_SIGNED);
                attendee.setSignTime(LocalDateTime.now());
                attendeeMapper.updateById(attendee);

                // 写入签到流水
                MeetingSignEntity sign = new MeetingSignEntity();
                sign.setTenantId(tenantId);
                sign.setMeetingId(meetingId);
                sign.setUserId(userId);
                sign.setClientIp(clientIp);
                meetingSignMapper.insert(sign);
                break;
            }
        }
    }

    @Override
    public MeetingDetailDTO getSignStatus(Long meetingId) {
        return getMeetingDetail(meetingId, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMeeting(Long meetingId) {
        MeetingEntity meeting = meetingMapper.selectById(meetingId);
        if (meeting == null) throw new RuntimeException("会议不存在");

        // 删除资源占用
        BookingEntity booking = bookingMapper.selectByBizId(BIZ_TYPE_MEETING, meetingId);
        if (booking != null) bookingMapper.deleteById(booking.getId());

        // 删除参会人
        attendeeMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<AttendeeEntity>()
                .eq(AttendeeEntity::getMeetingId, meetingId));

        // 删除签到流水
        meetingSignMapper.delete(new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<MeetingSignEntity>()
                .eq(MeetingSignEntity::getMeetingId, meetingId));

        // 删除会议
        meetingMapper.deleteById(meetingId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateMeetingTime(Long meetingId, Long userId, LocalDateTime startTime, LocalDateTime endTime) {
        MeetingEntity meeting = meetingMapper.selectById(meetingId);
        if (meeting == null) throw new RuntimeException("会议不存在");
        if (!meeting.getOrganizerId().equals(userId)) throw new RuntimeException("只有组织者可以修改会议");
        if (meeting.getStatus() == MEETING_STATUS_ENDED || meeting.getStatus() == MEETING_STATUS_RELEASED) {
            throw new RuntimeException("已结束的会议无法修改");
        }

        // 校验时间冲突
        int conflictCount = bookingMapper.selectTimeConflictCount(
                meeting.getTenantId(), meeting.getRoomId(), startTime, endTime);
        if (conflictCount > 0) throw new RuntimeException("该时段会议室已被占用");

        // 更新会议时间
        meeting.setStartTime(startTime);
        meeting.setEndTime(endTime);
        meetingMapper.updateById(meeting);

        // 更新资源占用时间
        BookingEntity booking = bookingMapper.selectByBizId(BIZ_TYPE_MEETING, meetingId);
        if (booking != null) {
            booking.setStartTime(startTime);
            booking.setEndTime(endTime);
            bookingMapper.updateById(booking);
        }

        // 发送时间变更通知给参会人
        String timeStr = startTime.format(DateTimeFormatter.ofPattern("MM月dd日 HH:mm"))
                + " ~ " + endTime.format(DateTimeFormatter.ofPattern("HH:mm"));
        List<AttendeeEntity> attendees = attendeeMapper.selectByMeetingId(meetingId);
        for (AttendeeEntity attendee : attendees) {
            NoticeDTO notice = new NoticeDTO();
            notice.setTenantId(meeting.getTenantId());
            notice.setNoticeType(NOTICE_TYPE_MEETING_UPDATE);
            notice.setTitle("会议时间已调整：" + meeting.getTitle());
            notice.setContent("会议《" + meeting.getTitle() + "》时间已调整为 " + timeStr + "，请留意");
            notice.setTargetUserId(attendee.getUserId());
            try {
                noticeFeignClient.sendNotice(notice);
            } catch (Exception ignored) {}
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void endMeeting(Long meetingId, Long userId, Long tenantId) {
        MeetingEntity meeting = meetingMapper.selectById(meetingId);
        if (meeting == null) throw new RuntimeException("会议不存在");
        if (!meeting.getOrganizerId().equals(userId)) throw new RuntimeException("只有组织者可以结束会议");
        if (meeting.getStatus() != MEETING_STATUS_IN_PROGRESS) throw new RuntimeException("只有进行中的会议才能结束");

        meeting.setStatus(MEETING_STATUS_ENDED);
        meetingMapper.updateById(meeting);

        // 释放资源占用
        BookingEntity booking = bookingMapper.selectByBizId(BIZ_TYPE_MEETING, meetingId);
        if (booking != null) {
            booking.setStatus(BOOKING_STATUS_RELEASED);
            bookingMapper.updateById(booking);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void releaseMeeting(Long meetingId) {
        MeetingEntity meeting = meetingMapper.selectPendingCheckIn(meetingId);
        if (meeting == null) {
            // 已签到或状态已变更，无需释放
            return;
        }

        // 超时释放（状态统一为已结束）
        meeting.setStatus(MEETING_STATUS_ENDED);
        meetingMapper.updateById(meeting);

        // 释放资源占用
        BookingEntity booking = bookingMapper.selectByBizId(BIZ_TYPE_MEETING, meetingId);
        if (booking != null) {
            booking.setStatus(BOOKING_STATUS_RELEASED);
            bookingMapper.updateById(booking);
        }

        // 发送释放通知
        List<AttendeeEntity> attendees = attendeeMapper.selectByMeetingId(meetingId);
        for (AttendeeEntity attendee : attendees) {
            NoticeDTO notice = new NoticeDTO();
            notice.setTenantId(meeting.getTenantId());
            notice.setNoticeType(NOTICE_TYPE_MEETING_RELEASE);
            notice.setTitle("会议已释放：" + meeting.getTitle());
            notice.setContent("会议《" + meeting.getTitle() + "》因组织者未签到已被系统自动释放");
            notice.setTargetUserId(attendee.getUserId());
            try {
                noticeFeignClient.sendNotice(notice);
            } catch (Exception ignored) {
            }
        }
    }
}
