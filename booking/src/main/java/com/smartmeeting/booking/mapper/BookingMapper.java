package com.smartmeeting.booking.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmeeting.common.entity.BookingEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface BookingMapper extends BaseMapper<BookingEntity> {

    /**
     * 统计时间冲突数量
     */
    @Select("SELECT COUNT(1) FROM res_booking " +
            "WHERE tenant_id = #{tenantId} " +
            "AND resource_id = #{resourceId} " +
            "AND start_time < #{endTime} " +
            "AND end_time > #{startTime} " +
            "AND status = 0")
    int selectTimeConflictCount(
            @Param("tenantId") Long tenantId,
            @Param("resourceId") Long resourceId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    /**
     * 查询指定会议的资源占用记录
     */
    @Select("SELECT * FROM res_booking WHERE biz_type = #{bizType} AND biz_id = #{bizId} AND status = 0")
    BookingEntity selectByBizId(@Param("bizType") String bizType, @Param("bizId") Long bizId);

    /**
     * 查询时间轴数据
     */
    @Select("SELECT b.*, r.name as resource_name FROM res_booking b " +
            "LEFT JOIN res_resource r ON b.resource_id = r.id " +
            "WHERE b.tenant_id = #{tenantId} " +
            "AND b.start_time >= #{date} " +
            "AND b.start_time < DATE_ADD(#{date}, INTERVAL 1 DAY) " +
            "AND b.status = 0 " +
            "ORDER BY b.resource_id, b.start_time")
    List<BookingEntity> selectTimelineBookings(
            @Param("tenantId") Long tenantId,
            @Param("date") LocalDateTime date);
}
