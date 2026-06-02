package com.smartmeeting.notice.controller;

import com.smartmeeting.common.dto.NoticeDTO;
import com.smartmeeting.common.dto.Result;
import com.smartmeeting.common.util.RequestUtil;
import com.smartmeeting.notice.service.NoticeService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notice")
public class NoticeController {

    @Autowired
    private NoticeService noticeService;

    /**
     * 内部调用 - 发送通知
     */
    @PostMapping("/inner/send")
    public Result<Void> sendNotice(@RequestBody NoticeDTO dto) {
        noticeService.sendNotice(dto);
        return Result.success();
    }

    /**
     * 获取通知列表
     */
    @GetMapping("/list")
    public Result<?> getNoticeList(HttpServletRequest request) {
        Long userId = RequestUtil.getUserId(request);
        return Result.success(noticeService.getNoticeList(userId));
    }

    /**
     * 获取未读通知
     */
    @GetMapping("/unread")
    public Result<?> getUnreadNotices(HttpServletRequest request) {
        Long userId = RequestUtil.getUserId(request);
        return Result.success(noticeService.getUnreadNotices(userId));
    }

    /**
     * 获取未读数量
     */
    @GetMapping("/unread/count")
    public Result<?> getUnreadCount(HttpServletRequest request) {
        Long userId = RequestUtil.getUserId(request);
        return Result.success(noticeService.getUnreadCount(userId));
    }

    /**
     * 标记已读
     */
    @PutMapping("/read/{noticeId}")
    public Result<?> markAsRead(@PathVariable Long noticeId, HttpServletRequest request) {
        Long userId = RequestUtil.getUserId(request);
        noticeService.markAsRead(noticeId, userId);
        return Result.success();
    }

    /**
     * 全部已读
     */
    @PutMapping("/read-all")
    public Result<?> markAllAsRead(HttpServletRequest request) {
        Long userId = RequestUtil.getUserId(request);
        noticeService.markAllAsRead(userId);
        return Result.success();
    }

    /**
     * 删除通知
     */
    @DeleteMapping("/{noticeId}")
    public Result<?> deleteNotice(@PathVariable Long noticeId, HttpServletRequest request) {
        Long userId = RequestUtil.getUserId(request);
        noticeService.deleteNotice(noticeId, userId);
        return Result.success();
    }
}
