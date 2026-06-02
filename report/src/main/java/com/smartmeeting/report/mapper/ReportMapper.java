package com.smartmeeting.report.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmeeting.common.entity.BookingEntity;
import com.smartmeeting.common.entity.MeetingEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface ReportMapper {

    /**
     * 会议室利用率统计
     */
    @Select("SELECT r.id, r.name, " +
            "COUNT(DISTINCT b.id) as booking_count, " +
            "COALESCE(SUM(TIMESTAMPDIFF(MINUTE, b.start_time, b.end_time)), 0) as total_minutes " +
            "FROM res_resource r " +
            "LEFT JOIN res_booking b ON r.id = b.resource_id AND b.status = 0 " +
            "AND b.start_time >= #{startTime} AND b.end_time <= #{endTime} " +
            "WHERE r.tenant_id = #{tenantId} AND r.type = 'ROOM' " +
            "GROUP BY r.id, r.name")
    List<Map<String, Object>> selectRoomUtilization(
            @Param("tenantId") Long tenantId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    /**
     * 部门会议统计
     */
    @Select("SELECT u.department, COUNT(m.id) as meeting_count " +
            "FROM biz_meeting m " +
            "JOIN sys_user u ON m.organizer_id = u.id " +
            "WHERE m.tenant_id = #{tenantId} " +
            "AND m.create_time >= #{startTime} AND m.create_time <= #{endTime} " +
            "GROUP BY u.department")
    List<Map<String, Object>> selectDepartmentStatistics(
            @Param("tenantId") Long tenantId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    /**
     * 月度会议趋势
     */
    @Select("SELECT DATE_FORMAT(m.create_time, '%Y-%m') as month, COUNT(*) as count " +
            "FROM biz_meeting m " +
            "WHERE m.tenant_id = #{tenantId} " +
            "AND m.create_time >= #{startTime} " +
            "GROUP BY DATE_FORMAT(m.create_time, '%Y-%m') " +
            "ORDER BY month")
    List<Map<String, Object>> selectMonthlyTrend(
            @Param("tenantId") Long tenantId,
            @Param("startTime") LocalDateTime startTime);

    /**
     * 获取今天会议室占用列表（时间轴）
     */
    @Select("SELECT b.*, r.name as room_name, m.title as meeting_title, m.organizer_id, " +
            "u.nickname as organizer_name " +
            "FROM res_booking b " +
            "JOIN res_resource r ON b.resource_id = r.id " +
            "JOIN biz_meeting m ON b.biz_id = m.id " +
            "LEFT JOIN sys_user u ON m.organizer_id = u.id " +
            "WHERE b.tenant_id = #{tenantId} " +
            "AND DATE(b.start_time) = #{date} " +
            "AND b.biz_type = 'MEETING' AND b.status = 0 " +
            "ORDER BY r.name, b.start_time")
    List<Map<String, Object>> selectTimelineData(
            @Param("tenantId") Long tenantId,
            @Param("date") String date);
}
