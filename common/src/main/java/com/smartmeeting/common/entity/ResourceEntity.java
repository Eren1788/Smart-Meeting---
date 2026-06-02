package com.smartmeeting.common.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

/**
 * 资源实体（会议室、公务车、培训室、共享工位）
 */
@Data
@TableName("res_resource")
public class ResourceEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String name;
    private String type;
    private Integer capacity;
    private String location;
    private Integer status;
}
