package com.smartmeeting.report.service;

import com.smartmeeting.common.util.RequestUtil;
import com.smartmeeting.report.mapper.ReportMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    @Autowired
    private ReportMapper reportMapper;

    /**
     * 会议室利用率
     */
    public List<Map<String, Object>> getRoomUtilization(Long tenantId, String startDate, String endDate) {
        LocalDateTime start = LocalDate.parse(startDate, DateTimeFormatter.ISO_LOCAL_DATE).atStartOfDay();
        LocalDateTime end = LocalDate.parse(endDate, DateTimeFormatter.ISO_LOCAL_DATE).plusDays(1).atStartOfDay();
        return reportMapper.selectRoomUtilization(tenantId, start, end);
    }

    /**
     * 部门会议统计
     */
    public List<Map<String, Object>> getDepartmentStatistics(Long tenantId, String startDate, String endDate) {
        LocalDateTime start = LocalDate.parse(startDate, DateTimeFormatter.ISO_LOCAL_DATE).atStartOfDay();
        LocalDateTime end = LocalDate.parse(endDate, DateTimeFormatter.ISO_LOCAL_DATE).plusDays(1).atStartOfDay();
        return reportMapper.selectDepartmentStatistics(tenantId, start, end);
    }

    /**
     * 月度会议趋势
     */
    public List<Map<String, Object>> getMonthlyTrend(Long tenantId, int months) {
        LocalDateTime start = LocalDate.now().minusMonths(months).atStartOfDay();
        return reportMapper.selectMonthlyTrend(tenantId, start);
    }

    /**
     * 时间轴排程数据
     */
    public List<Map<String, Object>> getTimelineData(Long tenantId, String date) {
        if (date == null) {
            date = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
        }
        return reportMapper.selectTimelineData(tenantId, date);
    }
}
