package com.smartmeeting.report.controller;

import com.smartmeeting.common.dto.Result;
import com.smartmeeting.common.util.RequestUtil;
import com.smartmeeting.report.service.MinutesService;
import com.smartmeeting.report.service.ReportService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
public class ReportController {

    @Autowired
    private ReportService reportService;

    @Autowired
    private MinutesService minutesService;

    // ===== 报表中心 =====

    @GetMapping("/api/report/room-utilization")
    public Result<?> getRoomUtilization(HttpServletRequest request,
                                        @RequestParam(required = false) String startDate,
                                        @RequestParam(required = false) String endDate) {
        Long tenantId = RequestUtil.getTenantId(request);
        return Result.success(reportService.getRoomUtilization(tenantId, startDate, endDate));
    }

    @GetMapping("/api/report/department-statistics")
    public Result<?> getDepartmentStatistics(HttpServletRequest request,
                                             @RequestParam(required = false) String startDate,
                                             @RequestParam(required = false) String endDate) {
        Long tenantId = RequestUtil.getTenantId(request);
        return Result.success(reportService.getDepartmentStatistics(tenantId, startDate, endDate));
    }

    @GetMapping("/api/report/monthly-trend")
    public Result<?> getMonthlyTrend(HttpServletRequest request,
                                     @RequestParam(defaultValue = "12") int months) {
        Long tenantId = RequestUtil.getTenantId(request);
        return Result.success(reportService.getMonthlyTrend(tenantId, months));
    }

    @GetMapping("/api/report/feishu-style/timeline")
    public Result<?> getTimeline(HttpServletRequest request,
                                 @RequestParam(required = false) String date) {
        Long tenantId = RequestUtil.getTenantId(request);
        return Result.success(reportService.getTimelineData(tenantId, date));
    }

    // ===== 会议纪要 =====

    @PostMapping("/api/minutes/create")
    public Result<?> createMinutes(HttpServletRequest request,
                                   @RequestBody Map<String, Object> params) {
        Long tenantId = RequestUtil.getTenantId(request);
        Long meetingId = Long.valueOf(params.get("meetingId").toString());
        String content = (String) params.get("content");
        return Result.success(minutesService.createMinutes(tenantId, meetingId, content));
    }

    @GetMapping("/api/minutes/detail/{meetingId}")
    public Result<?> getMinutesDetail(@PathVariable Long meetingId) {
        return Result.success(minutesService.getMinutesDetail(meetingId));
    }

    @PostMapping("/api/minutes/ai-summary/{meetingId}")
    public Result<?> generateAiSummary(@PathVariable Long meetingId) {
        try {
            return Result.success(minutesService.generateAiSummary(meetingId));
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
