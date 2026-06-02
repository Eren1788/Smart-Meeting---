package com.smartmeeting.resource.service;

import com.smartmeeting.common.dto.SmartRecommendDTO;
import com.smartmeeting.common.entity.DeviceEntity;
import com.smartmeeting.common.entity.ResourceEntity;

import java.util.List;

public interface ResourceService {

    /**
     * 获取会议室列表
     */
    List<ResourceEntity> getRoomList(Long tenantId);

    /**
     * 获取会议室详情
     */
    ResourceEntity getRoomDetail(Long roomId);

    /**
     * 获取设备列表
     */
    List<DeviceEntity> getDeviceList(Long tenantId);

    /**
     * 根据类型获取资源列表
     */
    List<ResourceEntity> getResourceListByType(Long tenantId, String type);

    /**
     * 智能推荐会议室（返回所有匹配会议室及可用状态）
     */
    List<com.smartmeeting.common.dto.RecommendResultDTO> smartRecommend(Long tenantId, SmartRecommendDTO dto);

    /**
     * 新增资源
     */
    Long addResource(ResourceEntity resource);

    /**
     * 更新资源
     */
    void updateResource(ResourceEntity resource);

    /**
     * 删除资源
     */
    void deleteResource(Long id);
}
