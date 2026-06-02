package com.smartmeeting.resource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartmeeting.common.entity.ResourceEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ResourceMapper extends BaseMapper<ResourceEntity> {

    /**
     * 查询时间段内可用的资源列表
     */
    @Select("SELECT r.* FROM res_resource r " +
            "WHERE r.tenant_id = #{tenantId} " +
            "AND r.type = #{type} " +
            "AND r.status = 1 " +
            "AND r.id NOT IN (" +
            "  SELECT b.resource_id FROM res_booking b " +
            "  WHERE b.tenant_id = #{tenantId} " +
            "  AND b.start_time < #{endTime} " +
            "  AND b.end_time > #{startTime} " +
            "  AND b.status = 0" +
            ")")
    List<ResourceEntity> selectAvailableResources(
            @Param("tenantId") Long tenantId,
            @Param("type") String type,
            @Param("startTime") java.time.LocalDateTime startTime,
            @Param("endTime") java.time.LocalDateTime endTime);

    /**
     * 检查指定资源在时间段内是否被占用
     */
    @Select("SELECT COUNT(1) FROM res_booking b " +
            "WHERE b.resource_id = #{roomId} " +
            "AND b.start_time < #{endTime} " +
            "AND b.end_time > #{startTime} " +
            "AND b.status = 0")
    int checkRoomOccupied(
            @Param("roomId") Long roomId,
            @Param("startTime") java.time.LocalDateTime startTime,
            @Param("endTime") java.time.LocalDateTime endTime);
}
