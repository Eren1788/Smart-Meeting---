package com.smartmeeting.booking.controller;

import com.smartmeeting.common.dto.MeetingCreateDTO;
import com.smartmeeting.common.dto.MeetingSignDTO;
import com.smartmeeting.common.dto.Result;
import com.smartmeeting.common.util.RequestUtil;
import com.smartmeeting.booking.service.BookingService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/booking")
public class BookingController {

    @Autowired
    private BookingService bookingService;

    @Autowired
    private com.smartmeeting.booking.service.QueueService queueService;

    /**
     * 创建会议（预约）
     */
    @PostMapping("/create")
    public Result<?> createMeeting(@RequestBody MeetingCreateDTO dto,
                                   HttpServletRequest request) {
        try {
            Long tenantId = RequestUtil.getTenantId(request);
            Long userId = RequestUtil.getUserId(request);
            Long meetingId = bookingService.bookAndCreateMeeting(dto, tenantId, userId);
            return Result.success(meetingId);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取我的会议
     */
    @GetMapping("/my")
    public Result<?> getMyMeetings(HttpServletRequest request) {
        Long tenantId = RequestUtil.getTenantId(request);
        Long userId = RequestUtil.getUserId(request);
        return Result.success(bookingService.getMyMeetings(tenantId, userId));
    }

    /**
     * 获取会议详情
     */
    @GetMapping("/detail/{meetingId}")
    public Result<?> getMeetingDetail(@PathVariable Long meetingId,
                                      HttpServletRequest request) {
        try {
            Long tenantId = RequestUtil.getTenantId(request);
            return Result.success(bookingService.getMeetingDetail(meetingId, tenantId));
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 取消会议
     */
    @PostMapping("/cancel/{meetingId}")
    public Result<?> cancelMeeting(@PathVariable Long meetingId,
                                   HttpServletRequest request) {
        try {
            Long tenantId = RequestUtil.getTenantId(request);
            Long userId = RequestUtil.getUserId(request);
            bookingService.cancelMeeting(meetingId, tenantId, userId);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 组织者签到
     */
    @PostMapping("/check-in/{meetingId}")
    public Result<?> checkIn(@PathVariable Long meetingId,
                             HttpServletRequest request) {
        try {
            Long tenantId = RequestUtil.getTenantId(request);
            Long userId = RequestUtil.getUserId(request);
            String ip = request.getRemoteAddr();
            bookingService.checkIn(meetingId, userId, tenantId, ip);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 参会人签到
     */
    @PostMapping("/attendee-sign/{meetingId}")
    public Result<?> attendeeSign(@PathVariable Long meetingId,
                                  HttpServletRequest request) {
        try {
            Long tenantId = RequestUtil.getTenantId(request);
            Long userId = RequestUtil.getUserId(request);
            String ip = request.getRemoteAddr();
            bookingService.attendeeSign(meetingId, userId, tenantId, ip);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 获取签到状态
     */
    @GetMapping("/sign-status/{meetingId}")
    public Result<?> getSignStatus(@PathVariable Long meetingId) {
        return Result.success(bookingService.getSignStatus(meetingId));
    }

    /**
     * 查询我的排队列表
     */
    @GetMapping("/my-queues")
    public Result<?> getMyQueues(HttpServletRequest request) {
        Long userId = RequestUtil.getUserId(request);
        return Result.success(queueService.getMyQueues(userId));
    }

    /**
     * 排队预约（会议室被占用时加入排队）
     */
    @PostMapping("/queue")
    public Result<?> queueBooking(@RequestBody MeetingCreateDTO dto,
                                  HttpServletRequest request) {
        try {
            Long tenantId = RequestUtil.getTenantId(request);
            Long userId = RequestUtil.getUserId(request);
            Long queueId = queueService.joinQueue(dto, tenantId, userId);
            return Result.success(queueId);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 结束会议
     */
    @PostMapping("/end/{meetingId}")
    public Result<?> endMeeting(@PathVariable Long meetingId, HttpServletRequest request) {
        try {
            Long userId = RequestUtil.getUserId(request);
            Long tenantId = RequestUtil.getTenantId(request);
            bookingService.endMeeting(meetingId, userId, tenantId);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 删除会议（物理删除，仅管理员）
     */
    @DeleteMapping("/delete/{meetingId}")
    public Result<?> deleteMeeting(@PathVariable Long meetingId) {
        try {
            bookingService.deleteMeeting(meetingId);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新会议时间
     */
    @PutMapping("/update-time/{meetingId}")
    public Result<?> updateMeetingTime(@PathVariable Long meetingId,
                                       HttpServletRequest request,
                                       @RequestBody MeetingCreateDTO dto) {
        try {
            Long userId = RequestUtil.getUserId(request);
            bookingService.updateMeetingTime(meetingId, userId, dto.getStartTime(), dto.getEndTime());
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
