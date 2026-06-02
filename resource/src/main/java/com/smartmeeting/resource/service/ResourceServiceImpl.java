package com.smartmeeting.resource.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartmeeting.common.dto.SmartRecommendDTO;
import com.smartmeeting.common.entity.DeviceEntity;
import com.smartmeeting.common.entity.ResourceEntity;
import com.smartmeeting.resource.mapper.DeviceMapper;
import com.smartmeeting.resource.mapper.ResourceMapper;
import com.smartmeeting.resource.mapper.RoomDeviceMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

import static com.smartmeeting.common.constant.SystemConstants.RESOURCE_TYPE_ROOM;

@Service
public class ResourceServiceImpl implements ResourceService {

    @Autowired
    private ResourceMapper resourceMapper;

    @Autowired
    private DeviceMapper deviceMapper;

    @Autowired
    private RoomDeviceMapper roomDeviceMapper;

    @Override
    public List<ResourceEntity> getRoomList(Long tenantId) {
        return resourceMapper.selectList(
                new LambdaQueryWrapper<ResourceEntity>()
                        .eq(ResourceEntity::getType, RESOURCE_TYPE_ROOM)
        );
    }

    @Override
    public ResourceEntity getRoomDetail(Long roomId) {
        return resourceMapper.selectById(roomId);
    }

    @Override
    public List<DeviceEntity> getDeviceList(Long tenantId) {
        return deviceMapper.selectList(null);
    }

    @Override
    public List<ResourceEntity> getResourceListByType(Long tenantId, String type) {
        return resourceMapper.selectList(
                new LambdaQueryWrapper<ResourceEntity>()
                        .eq(ResourceEntity::getType, type)
        );
    }

    @Override
    public Long addResource(ResourceEntity resource) {
        // 检查同类型下是否存在同名资源
        Long nameCount = resourceMapper.selectCount(
                new LambdaQueryWrapper<ResourceEntity>()
                        .eq(ResourceEntity::getType, resource.getType())
                        .eq(ResourceEntity::getName, resource.getName())
        );
        if (nameCount > 0) {
            throw new RuntimeException("该类型下已存在同名资源，请更换名称");
        }
        // 检查同类型下是否存在同一位置
        if (resource.getLocation() != null && !resource.getLocation().isEmpty()) {
            Long locCount = resourceMapper.selectCount(
                    new LambdaQueryWrapper<ResourceEntity>()
                            .eq(ResourceEntity::getType, resource.getType())
                            .eq(ResourceEntity::getLocation, resource.getLocation())
            );
            if (locCount > 0) {
                throw new RuntimeException("该位置已被同类型资源占用，请更换位置");
            }
        }
        resourceMapper.insert(resource);
        return resource.getId();
    }

    @Override
    public void updateResource(ResourceEntity resource) {
        // 检查同类型下是否存在同名资源（排除自身）
        Long nameCount = resourceMapper.selectCount(
                new LambdaQueryWrapper<ResourceEntity>()
                        .eq(ResourceEntity::getType, resource.getType())
                        .eq(ResourceEntity::getName, resource.getName())
                        .ne(ResourceEntity::getId, resource.getId())
        );
        if (nameCount > 0) {
            throw new RuntimeException("该类型下已存在同名资源，请更换名称");
        }
        // 检查同类型下是否存在同一位置（排除自身）
        if (resource.getLocation() != null && !resource.getLocation().isEmpty()) {
            Long locCount = resourceMapper.selectCount(
                    new LambdaQueryWrapper<ResourceEntity>()
                            .eq(ResourceEntity::getType, resource.getType())
                            .eq(ResourceEntity::getLocation, resource.getLocation())
                            .ne(ResourceEntity::getId, resource.getId())
            );
            if (locCount > 0) {
                throw new RuntimeException("该位置已被同类型资源占用，请更换位置");
            }
        }
        resourceMapper.updateById(resource);
    }

    @Override
    public void deleteResource(Long id) {
        resourceMapper.deleteById(id);
    }

    @Override
    public List<com.smartmeeting.common.dto.RecommendResultDTO> smartRecommend(Long tenantId, SmartRecommendDTO dto) {
        // 1. 获取所有会议室（按容量和设备过滤）
        List<ResourceEntity> allRooms = resourceMapper.selectList(
                new LambdaQueryWrapper<ResourceEntity>()
                        .eq(ResourceEntity::getType, RESOURCE_TYPE_ROOM)
                        .eq(ResourceEntity::getStatus, 1)
        );

        // 2. 容量过滤
        if (dto.getRequiredCapacity() != null && dto.getRequiredCapacity() > 0) {
            allRooms = allRooms.stream()
                    .filter(room -> room.getCapacity() >= dto.getRequiredCapacity())
                    .collect(Collectors.toList());
        }

        // 3. 设备过滤
        if (dto.getRequiredDeviceIds() != null && !dto.getRequiredDeviceIds().isEmpty()) {
            List<Long> requiredDevices = dto.getRequiredDeviceIds();
            allRooms = allRooms.stream()
                    .filter(room -> {
                        List<Long> roomDevices = roomDeviceMapper.selectDeviceIdsByRoomId(room.getId());
                        return roomDevices.containsAll(requiredDevices);
                    })
                    .collect(Collectors.toList());
        }

        // 4. 检查每个会议室的可用状态
        return allRooms.stream().map(room -> {
            boolean available = true;
            // 先查可用的，如果不在可用列表里就是被占用了
            List<ResourceEntity> availList = resourceMapper.selectAvailableResources(
                    1L, RESOURCE_TYPE_ROOM, dto.getStartTime(), dto.getEndTime());
            available = availList.stream().anyMatch(a -> a.getId().equals(room.getId()));

            com.smartmeeting.common.dto.RecommendResultDTO result = new com.smartmeeting.common.dto.RecommendResultDTO();
            result.setId(room.getId());
            result.setName(room.getName());
            result.setCapacity(room.getCapacity());
            result.setLocation(room.getLocation());
            result.setStatus(room.getStatus());
            result.setAvailable(available);
            return result;
        }).collect(Collectors.toList());
    }
}
