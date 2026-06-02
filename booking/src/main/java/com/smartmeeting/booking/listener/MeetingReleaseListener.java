package com.smartmeeting.booking.listener;

import com.smartmeeting.booking.service.BookingService;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import static com.smartmeeting.common.constant.SystemConstants.DELAY_QUEUE;

/**
 * MQ延迟消息消费者 - 处理会议超时释放
 */
@Component
public class MeetingReleaseListener {

    @Autowired
    private BookingService bookingService;

    @RabbitListener(queues = DELAY_QUEUE)
    public void handleMeetingRelease(Long meetingId) {
        try {
            bookingService.releaseMeeting(meetingId);
        } catch (Exception e) {
            // 记录日志，防止消息丢失
            System.err.println("处理会议释放失败，meetingId=" + meetingId + ", error=" + e.getMessage());
        }
    }
}
