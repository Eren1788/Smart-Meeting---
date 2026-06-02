package com.smartmeeting.resource.controller;

import com.smartmeeting.common.dto.SmartRecommendDTO;
import com.smartmeeting.common.dto.Result;
import com.smartmeeting.common.entity.ResourceEntity;
import com.smartmeeting.common.util.RequestUtil;
import com.smartmeeting.resource.service.ResourceService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/resource")
public class ResourceController {

    @Autowired
    private ResourceService resourceService;

    /**
     * 获取会议室列表
     */
    @GetMapping("/room/list")
    public Result<?> getRoomList(HttpServletRequest request) {
        Long tenantId = RequestUtil.getTenantId(request);
        return Result.success(resourceService.getRoomList(tenantId));
    }

    /**
     * 获取会议室详情
     */
    @GetMapping("/room/{id}")
    public Result<?> getRoomDetail(@PathVariable Long id) {
        return Result.success(resourceService.getRoomDetail(id));
    }

    /**
     * 获取设备列表
     */
    @GetMapping("/device/list")
    public Result<?> getDeviceList(HttpServletRequest request) {
        Long tenantId = RequestUtil.getTenantId(request);
        return Result.success(resourceService.getDeviceList(tenantId));
    }

    /**
     * 智能推荐会议室
     */
    @PostMapping("/smart-recommend")
    public Result<?> smartRecommend(HttpServletRequest request,
                                    @RequestBody SmartRecommendDTO dto) {
        Long tenantId = RequestUtil.getTenantId(request);
        return Result.success(resourceService.smartRecommend(tenantId, dto));
    }

    /**
     * 根据类型获取资源列表
     */
    @GetMapping("/list")
    public Result<?> getResourceList(HttpServletRequest request,
                                     @RequestParam(defaultValue = "ROOM") String type) {
        Long tenantId = RequestUtil.getTenantId(request);
        return Result.success(resourceService.getResourceListByType(tenantId, type));
    }

    /**
     * 新增资源
     */
    @PostMapping("/add")
    public Result<?> addResource(HttpServletRequest request, @RequestBody ResourceEntity resource) {
        try {
            Long tenantId = RequestUtil.getTenantId(request);
            resource.setTenantId(tenantId);
            return Result.success(resourceService.addResource(resource));
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }

    /**
     * 更新资源
     */
    @PutMapping("/update")
    public Result<?> updateResource(@RequestBody ResourceEntity resource) {
        resourceService.updateResource(resource);
        return Result.success();
    }

    /**
     * 删除资源
     */
    @DeleteMapping("/delete/{id}")
    public Result<?> deleteResource(@PathVariable Long id) {
        resourceService.deleteResource(id);
        return Result.success();
    }
}
