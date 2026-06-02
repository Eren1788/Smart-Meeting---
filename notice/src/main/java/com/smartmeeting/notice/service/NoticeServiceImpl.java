package com.smartmeeting.notice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartmeeting.common.dto.NoticeDTO;
import com.smartmeeting.common.entity.NoticeEntity;
import com.smartmeeting.notice.mapper.NoticeMapper;
import com.smartmeeting.notice.websocket.MultiDeviceWebSocketServer;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NoticeServiceImpl implements NoticeService {

    @Autowired
    private NoticeMapper noticeMapper;

    @Autowired
    private MultiDeviceWebSocketServer webSocketServer;

    @Override
    public void sendNotice(NoticeDTO dto) {
        // 1. 落库
        NoticeEntity notice = new NoticeEntity();
        notice.setTenantId(dto.getTenantId());
        notice.setTitle(dto.getTitle());
        notice.setNoticeType(dto.getNoticeType());
        notice.setContent(dto.getContent());
        notice.setTargetUserId(dto.getTargetUserId());
        notice.setIsRead(0);
        noticeMapper.insert(notice);

        // 2. WebSocket推送
        webSocketServer.sendNoticeToUser(dto.getTargetUserId(), notice);
    }

    @Override
    public List<NoticeEntity> getNoticeList(Long userId) {
        return noticeMapper.selectList(
                new LambdaQueryWrapper<NoticeEntity>()
                        .eq(NoticeEntity::getTargetUserId, userId)
                        .orderByDesc(NoticeEntity::getCreateTime)
        );
    }

    @Override
    public List<NoticeEntity> getUnreadNotices(Long userId) {
        return noticeMapper.selectUnreadByUserId(userId);
    }

    @Override
    public Long getUnreadCount(Long userId) {
        return noticeMapper.selectCount(
                new LambdaQueryWrapper<NoticeEntity>()
                        .eq(NoticeEntity::getTargetUserId, userId)
                        .eq(NoticeEntity::getIsRead, 0)
        );
    }

    @Override
    public void markAsRead(Long noticeId, Long userId) {
        NoticeEntity notice = noticeMapper.selectById(noticeId);
        if (notice != null && notice.getTargetUserId().equals(userId)) {
            notice.setIsRead(1);
            noticeMapper.updateById(notice);
        }
    }

    @Override
    public void markAllAsRead(Long userId) {
        noticeMapper.readAllByUserId(userId);
    }

    @Override
    public void deleteNotice(Long noticeId, Long userId) {
        NoticeEntity notice = noticeMapper.selectById(noticeId);
        if (notice != null && notice.getTargetUserId().equals(userId)) {
            noticeMapper.deleteById(noticeId);
        }
    }
}
