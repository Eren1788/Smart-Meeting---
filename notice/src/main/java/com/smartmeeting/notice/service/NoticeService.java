package com.smartmeeting.notice.service;

import com.smartmeeting.common.dto.NoticeDTO;
import com.smartmeeting.common.entity.NoticeEntity;

import java.util.List;

public interface NoticeService {

    /**
     * 发送通知
     */
    void sendNotice(NoticeDTO dto);

    /**
     * 查询用户通知列表
     */
    List<NoticeEntity> getNoticeList(Long userId);

    /**
     * 查询未读通知
     */
    List<NoticeEntity> getUnreadNotices(Long userId);

    /**
     * 获取未读数量
     */
    Long getUnreadCount(Long userId);

    /**
     * 标记已读
     */
    void markAsRead(Long noticeId, Long userId);

    /**
     * 全部标记已读
     */
    void markAllAsRead(Long userId);

    /**
     * 删除通知
     */
    void deleteNotice(Long noticeId, Long userId);
}
