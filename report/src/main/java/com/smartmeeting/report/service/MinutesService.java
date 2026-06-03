package com.smartmeeting.report.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartmeeting.common.entity.MinutesEntity;
import com.smartmeeting.report.ai.AiProvider;
import com.smartmeeting.report.mapper.MinutesMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class MinutesService {

    @Autowired
    private MinutesMapper minutesMapper;

    @Autowired
    private AiProvider aiProvider;

    /**
     * 创建或更新会议纪要
     */
    public MinutesEntity createMinutes(Long tenantId, Long meetingId, String content) {
        MinutesEntity minutes = minutesMapper.selectOne(
                new LambdaQueryWrapper<MinutesEntity>()
                        .eq(MinutesEntity::getMeetingId, meetingId));
        if (minutes == null) {
            minutes = new MinutesEntity();
            minutes.setTenantId(tenantId);
            minutes.setMeetingId(meetingId);
            minutes.setContent(content);
            minutesMapper.insert(minutes);
        } else {
            minutes.setContent(content);
            minutesMapper.updateById(minutes);
        }
        return minutes;
    }

    /**
     * 获取会议纪要详情
     */
    public MinutesEntity getMinutesDetail(Long meetingId) {
        MinutesEntity minutes = minutesMapper.selectOne(
                new LambdaQueryWrapper<MinutesEntity>()
                        .eq(MinutesEntity::getMeetingId, meetingId));
        if (minutes == null) {
            minutes = new MinutesEntity();
            minutes.setMeetingId(meetingId);
        }
        return minutes;
    }

    /**
     * AI生成会议摘要
     */
    public MinutesEntity generateAiSummary(Long meetingId) {
        MinutesEntity minutes = minutesMapper.selectOne(
                new LambdaQueryWrapper<MinutesEntity>()
                        .eq(MinutesEntity::getMeetingId, meetingId));
        if (minutes == null || minutes.getContent() == null) {
            throw new RuntimeException("会议纪要内容为空，请先录入");
        }

        String summary = aiProvider.generateExtract(minutes.getContent());
        minutes.setAiSummary(summary);
        minutesMapper.updateById(minutes);
        return minutes;
    }
}
